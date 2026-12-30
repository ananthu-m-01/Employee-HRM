package com.employeehrm.dto;

import java.util.List;
import java.util.Map;

/**
 * `understood` is how the question was read and `query` is what was run. When it can't be answered there is only a `problem`.
 * `total` is how many rows match, which can be more than are sent. `country` is the only one that was looked in, if there is a limit.
 */
public record QuestionAnswer(String problem, String understood, String country, String query, Long total, List<Column> columns, List<Map<String, Object>> rows) {
    /** `type` is text, number, decimal, money or date. */
    public record Column(String id, String label, String type) {}

    public static QuestionAnswer cannot(String problem) {
        return new QuestionAnswer(problem, null, null, null, null, null, null);
    }
}
