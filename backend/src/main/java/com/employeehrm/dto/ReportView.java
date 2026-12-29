package com.employeehrm.dto;

import java.util.List;
import java.util.Map;

/** A report as the app shows it. `total` counts every row, not only the ones sent. */
public record ReportView(List<Column> columns, List<Map<String, Object>> rows, long total, List<Figure> figures, Measure measure, List<Bar> breakdown) {
    public record Column(String id, String label, String type) {}

    public record Figure(String label, double value, String type) {}

    public record Measure(String label, String type) {}

    public record Bar(String name, double value) {}
}
