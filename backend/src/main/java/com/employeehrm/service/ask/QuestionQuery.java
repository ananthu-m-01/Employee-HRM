package com.employeehrm.service.ask;

import com.employeehrm.dto.QuestionAnswer.Column;
import com.employeehrm.service.ask.QuestionPlan.Answer;
import com.employeehrm.service.ask.QuestionPlan.Condition;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Writes the SELECT for a plan. The SQL only ever comes from here and from Field, and every value is sent
 * separately from it, so neither a question nor Claude can run anything else or reach another country.
 */
public final class QuestionQuery {
    static final int MOST_ROWS = 200;
    private static final int MOST_CONDITIONS = 20;
    private static final int MOST_VALUES = 50;
    private static final int MOST_COLUMNS = 8;

    private final QuestionPlan plan;
    private final Set<Field> used = new LinkedHashSet<>();
    private final List<Object> values = new ArrayList<>();
    private final List<Column> columns = new ArrayList<>();
    private final String matching;
    private final String limited;

    /** The plan doesn't make sense, which asking again in other words can fix. */
    static class UnclearPlan extends RuntimeException {
        UnclearPlan(String message) {
            super(message);
        }
    }

    /** An empty country means all of them. */
    QuestionQuery(QuestionPlan plan, String country, LocalDate today) {
        this.plan = plan;
        check(plan.conditions().size() <= MOST_CONDITIONS, "too many conditions");
        plan.conditions().forEach(condition -> used.add(condition.field()));
        String select = plan.answer() == Answer.LIST ? list() : summary();
        String from = "\nfrom employees e" + joins();
        String where = where(country, today);
        matching = select + from + where + (plan.answer() != Answer.LIST && plan.groupBy().isPresent() ? "\ngroup by " + plan.groupBy().get().sql : "");
        int limit = plan.limit() > 0 ? Math.min(plan.limit(), MOST_ROWS) : MOST_ROWS;
        limited = matching + order() + (isSingle() ? "" : "\nlimit " + limit);
    }

    private String list() {
        Set<Field> shown = new LinkedHashSet<>();
        shown.add(Field.NAME);
        shown.addAll(used);
        plan.sortBy().ifPresent(shown::add);
        shown.addAll(plan.columns());
        List<Field> kept = shown.stream().limit(MOST_COLUMNS).toList();
        used.addAll(kept);
        plan.sortBy().ifPresent(used::add);
        kept.forEach(field -> columns.add(new Column(field.id(), field.label, field.type)));
        return "select e.id, " + kept.stream().map(field -> field.sql + " as " + field.id()).collect(Collectors.joining(", "));
    }

    private String summary() {
        String group = "";
        if (plan.groupBy().isPresent()) {
            Field field = plan.groupBy().get();
            check(field.isText(), "grouped by something that isn't text");
            used.add(field);
            columns.add(new Column(field.id(), field.label, field.type));
            group = field.sql + " as " + field.id() + ", ";
        }
        if (plan.answer() == Answer.COUNT) {
            columns.add(new Column("result", "People", "number"));
            return "select " + group + "count(*) as result";
        }
        Field measure = plan.measure().filter(Field::isNumber).orElseThrow(() -> new UnclearPlan("nothing to work out"));
        used.add(measure);
        String function = switch (plan.answer()) {
            case AVERAGE -> "avg";
            case TOTAL -> "sum";
            case HIGHEST -> "max";
            default -> "min";
        };
        String type = plan.answer() == Answer.AVERAGE && measure.type.equals("number") ? "decimal" : measure.type;
        String label = plan.answer().name().charAt(0) + plan.answer().name().substring(1).toLowerCase(Locale.ROOT) + " " + measure.label.toLowerCase(Locale.ROOT);
        columns.add(new Column("result", label, type));
        return "select " + group + function + "(" + measure.sql + ") as result";
    }

    private String joins() {
        StringBuilder joins = new StringBuilder();
        used.stream().filter(field -> field.table == Field.Table.LEAVE_LEFT).map(field -> field.kind).distinct().forEach(kind ->
                joins.append("\nleft join leave_left ").append(Field.alias(kind)).append(" on ").append(Field.alias(kind)).append(".employee_id = e.id and ")
                        .append(Field.alias(kind)).append(".kind = '").append(kind).append("'"));
        if (used.stream().noneMatch(Field::hasPeriod)) return joins.toString();

        LocalDate from = date(plan.periodFrom());
        LocalDate to = date(plan.periodTo());
        check(!to.isBefore(from), "the period ends before it starts");
        if (uses(Field.Table.ATTENDANCE)) {
            joins.append("""

                    left join (
                      select employee_id, count(case when status = 'Late' then 1 end) as days_late, count(case when status = 'On time' then 1 end) as days_on_time,
                        count(case when status = 'Absent' then 1 end) as days_absent, count(case when half_day then 1 end) as half_days
                      from attendance where work_date between ? and ? group by employee_id
                    ) a on a.employee_id = e.id""");
            values.add(from);
            values.add(to);
        }
        if (uses(Field.Table.REQUESTS)) {
            joins.append("""

                    left join (
                      select employee_id, count(case when status = 'approved' then 1 end) as approved, count(case when status = 'pending' then 1 end) as pending
                      from leave_requests where to_date >= ? and from_date <= ? group by employee_id
                    ) r on r.employee_id = e.id""");
            values.add(from);
            values.add(to);
        }
        return joins.toString();
    }

    private boolean uses(Field.Table table) {
        return used.stream().anyMatch(field -> field.table == table);
    }

    private String where(String country, LocalDate today) {
        List<String> parts = new ArrayList<>();
        if (!country.isEmpty()) {
            parts.add("e.country = ?");
            values.add(country);
        }
        if (!plan.includeLeavers()) {
            parts.add("(e.last_day is null or e.last_day >= ?)");
            values.add(today);
        }
        plan.conditions().forEach(condition -> parts.add(condition(condition)));
        return parts.isEmpty() ? "" : "\nwhere " + String.join("\n  and ", parts);
    }

    private String condition(Condition condition) {
        Field field = condition.field();
        String sql = field.sql;
        switch (condition.operator()) {
            case IS_EMPTY:
                return sql + " is null";
            case IS_NOT_EMPTY:
                return sql + " is not null";
            case IS, IS_NOT:
                check(!condition.values().isEmpty() && condition.values().size() <= MOST_VALUES, "no values, or too many");
                condition.values().forEach(value -> values.add(value(field, value)));
                String any = (field.isText() ? "lower(" + sql + ")" : sql) + " in (" + String.join(", ", condition.values().stream().map(value -> "?").toList()) + ")";
                return condition.operator() == QuestionPlan.Operator.IS ? any : "(" + sql + " is null or not " + any + ")";
            case CONTAINS:
                check(field.isText(), "looks for text in something else");
                values.add("%" + ((String) value(field, only(condition))).replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%");
                return "lower(" + sql + ") like ? escape '!'";
            default:
                check(!field.isText(), "compares text as if it were a number");
                values.add(value(field, only(condition)));
                return sql + switch (condition.operator()) {
                    case MORE_THAN -> " > ?";
                    case AT_LEAST -> " >= ?";
                    case LESS_THAN -> " < ?";
                    default -> " <= ?";
                };
        }
    }

    private static String only(Condition condition) {
        check(condition.values().size() == 1, "needs one value");
        return condition.values().getFirst();
    }

    private static Object value(Field field, String text) {
        String value = text.trim();
        check(!value.isEmpty() && value.length() <= 200 && value.indexOf('\0') < 0, "an unusable value");
        if (field.isText()) return value.toLowerCase(Locale.ROOT);
        if (field.isDate()) return date(value);
        check(value.matches("-?\\d{1,12}(\\.\\d{1,4})?"), "not a number");
        return new BigDecimal(value);
    }

    private static LocalDate date(String text) {
        check(text.matches("(19|20)\\d\\d-\\d\\d-\\d\\d"), "not a date");
        try {
            return LocalDate.parse(text);
        } catch (java.time.format.DateTimeParseException exception) {
            throw new UnclearPlan("not a date");
        }
    }

    private String order() {
        if (isSingle()) return "";
        if (plan.answer() != Answer.LIST) return "\norder by result " + (plan.answer() == Answer.LOWEST ? "asc" : "desc") + " nulls last, " + plan.groupBy().get().sql;
        return "\norder by " + plan.sortBy().filter(field -> field != Field.NAME).map(field -> field.sql + (plan.descending() ? " desc" : "") + " nulls last, ").orElse("")
                + "e.name" + (plan.sortBy().filter(field -> field == Field.NAME).isPresent() && plan.descending() ? " desc" : "") + ", e.id";
    }

    /** One number for everyone, rather than rows. */
    boolean isSingle() {
        return plan.answer() != Answer.LIST && plan.groupBy().isEmpty();
    }

    public List<Column> columns() {
        return columns;
    }

    public List<Object> values() {
        return values;
    }

    public String sql() {
        return limited;
    }

    public String countSql() {
        return "select count(*) from (" + matching + ") matching";
    }

    /** The same query with its values written in, for reading or running by hand. */
    public String readable() {
        StringBuilder text = new StringBuilder();
        var next = ((Collection<Object>) values).iterator();
        for (char letter : limited.toCharArray()) {
            if (letter == '?') text.append(literal(next.next()));
            else text.append(letter);
        }
        return text.toString();
    }

    private static String literal(Object value) {
        return switch (value) {
            case BigDecimal number -> number.toPlainString();
            case LocalDate day -> "date '" + day + "'";
            default -> "'" + value.toString().replace("'", "''") + "'";
        };
    }

    private static void check(boolean fine, String problem) {
        if (!fine) throw new UnclearPlan(problem);
    }
}
