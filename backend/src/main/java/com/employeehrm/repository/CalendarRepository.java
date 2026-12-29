package com.employeehrm.repository;

import com.employeehrm.dto.CalendarDayCount;
import com.employeehrm.dto.CalendarEntry;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** First days (start), last days (end), birthdays (birthday) and work anniversaries (years). An empty country means all of them. */
@Repository
public class CalendarRepository {
    private static final String REACHED = " and (:country = '' or e.country = :country)";
    private static final String WORKING = REACHED + " and k.on_day >= e.start_date and (e.last_day is null or k.on_day <= e.last_day)";

    private final JdbcClient jdbc;

    CalendarRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<CalendarDayCount> countByDay(LocalDate from, LocalDate to, String country) {
        return jdbc.sql("select on_day, type, count(*), min(name) from (" + events(from, to) + ") x group by on_day, type order by on_day, type")
                .param("from", from).param("to", to).param("country", country)
                .query((row, index) -> new CalendarDayCount(row.getObject(1, LocalDate.class), row.getString(2), row.getInt(3), row.getString(4))).list();
    }

    public List<CalendarEntry> findOnDay(LocalDate day, Set<String> types, int limit, String country) {
        return jdbc.sql("select type, id, name, title, start_date from (" + events(day, day) + ") x where type in (:types)"
                        + " order by case type when 'start' then 1 when 'end' then 2 when 'birthday' then 3 else 4 end, name, id limit :limit")
                .param("from", day).param("to", day).param("country", country).param("types", types).param("limit", limit)
                .query((row, index) -> new CalendarEntry(row.getString(1), row.getLong(2), row.getString(3), row.getString(4), row.getObject(5, LocalDate.class))).list();
    }

    /** `k` lists each day with its month and day as one number, so 25 December is 1225. Only dates go into the text. */
    private static String events(LocalDate from, LocalDate to) {
        String days = from.datesUntil(to.plusDays(1)).map(CalendarRepository::keys).collect(Collectors.joining(","));
        String fields = "e.id, e.name, e.title, e.start_date from ";
        return "select e.start_date on_day, 'start' type, " + fields + "employees e where e.start_date between :from and :to" + REACHED
                + " union all select e.last_day, 'end', " + fields + "employees e where e.last_day between :from and :to" + REACHED
                + " union all select k.on_day, 'birthday', " + fields + "(values " + days + ") k(on_day, md) join employees e on " + monthAndDay("e.birthday") + " = k.md" + WORKING
                + " union all select k.on_day, 'years', " + fields + "(values " + days + ") k(on_day, md) join employees e on " + monthAndDay("e.start_date") + " = k.md" + WORKING + " and k.on_day > e.start_date";
    }

    /** In a common year, 28 February also stands for the 29th. */
    private static String keys(LocalDate day) {
        int key = day.getMonthValue() * 100 + day.getDayOfMonth();
        String row = "(date '" + day + "', " + key + ")";
        return key == 228 && !day.isLeapYear() ? row + ",(date '" + day + "', 229)" : row;
    }

    private static String monthAndDay(String column) {
        return "cast(extract(month from " + column + ") * 100 + extract(day from " + column + ") as integer)";
    }
}
