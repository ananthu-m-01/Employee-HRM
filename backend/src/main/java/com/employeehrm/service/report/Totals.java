package com.employeehrm.service.report;

import java.util.HashMap;
import java.util.Map;

/** Running totals over a report's rows, so none of the rows have to be kept. */
final class Totals {
    private final Map<String, Double> sums = new HashMap<>();
    private final Map<String, Long> counts = new HashMap<>();
    private long rows;

    void add(Map<String, Object> row) {
        rows++;
        row.forEach((column, value) -> {
            if (value instanceof Number amount) sums.merge(column, amount.doubleValue(), Double::sum);
            else if (value != null && (column.equals("status") || column.equals("change"))) counts.merge(value.toString(), 1L, Long::sum);
        });
    }

    long rows() {
        return rows;
    }

    double sum(String column) {
        return sums.getOrDefault(column, 0.0);
    }

    double average(String column) {
        return rows == 0 ? 0 : sum(column) / rows;
    }

    long count(String value) {
        return counts.getOrDefault(value, 0L);
    }

    double onTimeRate() {
        double worked = sum("onTime") + sum("late") + sum("absent");
        return worked == 0 ? 0 : sum("onTime") / worked * 100;
    }
}
