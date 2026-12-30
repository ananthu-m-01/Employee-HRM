package com.employeehrm.service.ask;

/** Everything a question can be about, and the SQL that reads it. Claude only picks from these names. */
public enum Field {
    NAME("Name", "text", "e.name"),
    TITLE("Job title", "text", "e.title"),
    DEPARTMENT("Department", "text", "e.department"),
    LEAD("Lead", "text", "e.lead_name"),
    COUNTRY("Country", "text", "e.country"),
    LOCATION("Location", "text", "e.location"),
    CONTRACT("Contract", "text", "e.contract_type"),
    WORKING_FORMAT("Working format", "text", "e.working_format"),
    STATUS("Status", "text", "e.status"),
    GENDER("Gender", "text", "e.gender"),
    START_DATE("Start date", "date", "e.start_date"),
    LAST_DAY("Last day", "date", "e.last_day"),
    BIRTHDAY_MONTH("Birthday month", "number", "extract(month from e.birthday)"),
    MONTHLY_PAY("Monthly pay", "money", "e.salary"),
    ANNUAL_LEAVE_LEFT("Annual leave left", "Annual leave", true),
    ANNUAL_LEAVE_USED("Annual leave used", "Annual leave", false),
    CASUAL_LEAVE_LEFT("Casual leave left", "Casual leave", true),
    CASUAL_LEAVE_USED("Casual leave used", "Casual leave", false),
    SICK_LEAVE_LEFT("Sick leave left", "Sick leave", true),
    SICK_LEAVE_USED("Sick leave used", "Sick leave", false),
    COMP_OFF_LEFT("Comp off left", "Comp off", true),
    COMP_OFF_USED("Comp off used", "Comp off", false),
    OPTIONAL_HOLIDAY_LEFT("Optional holiday left", "Optional holiday", true),
    OPTIONAL_HOLIDAY_USED("Optional holiday used", "Optional holiday", false),
    SPECIAL_LEAVE_LEFT("Special occasion leave left", "Special occasion leave", true),
    SPECIAL_LEAVE_USED("Special occasion leave used", "Special occasion leave", false),
    PATERNITY_LEAVE_LEFT("Paternity leave left", "Paternity leave", true),
    PATERNITY_LEAVE_USED("Paternity leave used", "Paternity leave", false),
    MATERNITY_LEAVE_LEFT("Maternity leave left", "Maternity leave", true),
    MATERNITY_LEAVE_USED("Maternity leave used", "Maternity leave", false),
    DAYS_LATE("Days late", Table.ATTENDANCE, "days_late"),
    DAYS_ON_TIME("Days on time", Table.ATTENDANCE, "days_on_time"),
    DAYS_ABSENT("Days absent", Table.ATTENDANCE, "days_absent"),
    HALF_DAYS("Half days", Table.ATTENDANCE, "half_days"),
    APPROVED_LEAVE_REQUESTS("Approved leave requests", Table.REQUESTS, "approved"),
    PENDING_LEAVE_REQUESTS("Pending leave requests", Table.REQUESTS, "pending");

    enum Table { EMPLOYEES, LEAVE_LEFT, ATTENDANCE, REQUESTS }

    final String label;
    final String type;
    final String sql;
    final Table table;
    /** For LEAVE_LEFT only. */
    final String kind;

    Field(String label, String type, String sql) {
        this(label, type, sql, Table.EMPLOYEES, null);
    }

    Field(String label, String kind, boolean left) {
        this(label, "number", alias(kind) + (left ? ".days_left" : ".used"), Table.LEAVE_LEFT, kind);
    }

    /** Counted within the question's period. */
    Field(String label, Table table, String column) {
        this(label, "number", "coalesce(" + (table == Table.ATTENDANCE ? "a." : "r.") + column + ", 0)", table, null);
    }

    Field(String label, String type, String sql, Table table, String kind) {
        this.label = label;
        this.type = type;
        this.sql = sql;
        this.table = table;
        this.kind = kind;
    }

    static String alias(String kind) {
        return kind.toLowerCase(java.util.Locale.ROOT).replace(' ', '_');
    }

    String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    boolean isText() {
        return type.equals("text");
    }

    boolean isDate() {
        return type.equals("date");
    }

    boolean isNumber() {
        return !isText() && !isDate();
    }

    boolean hasPeriod() {
        return table == Table.ATTENDANCE || table == Table.REQUESTS;
    }
}
