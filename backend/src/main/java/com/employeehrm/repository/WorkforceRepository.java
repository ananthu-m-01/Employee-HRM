package com.employeehrm.repository;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Counts people. They count from their start date up to and including their last working day. An empty country means all of them. */
@Repository
public class WorkforceRepository {
    private static final String WORKING = " from employees where start_date <= :day and (last_day is null or last_day >= :day) and (:country = '' or country = :country)";

    private final JdbcClient jdbc;

    WorkforceRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public int headcount(LocalDate day, String country) {
        return jdbc.sql("select count(*)" + WORKING).param("day", day).param("country", country).query(Integer.class).single();
    }

    /** How many work each way: `column` is working_format or contract_type. */
    public Map<String, Integer> split(String column, LocalDate day, String country) {
        Map<String, Integer> counts = new HashMap<>();
        jdbc.sql("select " + column + ", count(*)" + WORKING + " group by " + column).param("day", day).param("country", country).query(row -> {
            counts.put(row.getString(1), row.getInt(2));
        });
        return counts;
    }

    /** How many started (start_date) or left (last_day) in each month, up to and including `until`. */
    public Map<YearMonth, Integer> byMonth(String column, YearMonth first, LocalDate until, String country) {
        Map<YearMonth, Integer> counts = new HashMap<>();
        jdbc.sql("select y, m, count(*) from (select extract(year from " + column + ") y, extract(month from " + column + ") m from employees where "
                        + column + " between :from and :until and (:country = '' or country = :country)) days group by y, m")
                .param("from", first.atDay(1)).param("until", until).param("country", country)
                .query(row -> {
                    counts.put(YearMonth.of(row.getInt(1), row.getInt(2)), row.getInt(3));
                });
        return counts;
    }
}
