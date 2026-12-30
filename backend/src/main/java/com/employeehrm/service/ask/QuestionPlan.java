package com.employeehrm.service.ask;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import java.util.List;
import java.util.Optional;

/** What Claude turns a question into. It is only a choice of fields and values; QuestionQuery checks it and writes the SQL. */
public record QuestionPlan(
        @JsonPropertyDescription("Empty when the question can be answered with these fields. Otherwise one short sentence for the person asking, saying what can't be answered. The rest is then ignored.")
        String problem,
        @JsonPropertyDescription("One plain sentence saying exactly what is being looked up, including any assumption made. Never guess the answer.")
        String understood,
        @JsonPropertyDescription("LIST gives people. COUNT gives how many people. The others work on `measure`.")
        Answer answer,
        @JsonPropertyDescription("The number to average, total or compare. Empty for LIST and COUNT.")
        Optional<Field> measure,
        @JsonPropertyDescription("Gives one result for each value of this text field, such as each department. Empty for LIST, or for a single result.")
        Optional<Field> groupBy,
        @JsonPropertyDescription("All of these must hold.")
        List<Condition> conditions,
        @JsonPropertyDescription("For LIST: extra fields worth showing. The name and the fields in conditions are always shown.")
        List<Field> columns,
        @JsonPropertyDescription("For LIST: what to order by. Empty means by name.")
        Optional<Field> sortBy,
        boolean descending,
        @JsonPropertyDescription("For LIST or groups: how many to give when the question asks for a number of them, such as the top 5. Otherwise 0.")
        int limit,
        @JsonPropertyDescription("First day, as YYYY-MM-DD, for attendance and leave request fields. Empty when none are used.")
        String periodFrom,
        @JsonPropertyDescription("Last day of that period, as YYYY-MM-DD. The same as periodFrom for a single day.")
        String periodTo,
        @JsonPropertyDescription("True only when the question is about people who have already left, or includes them.")
        boolean includeLeavers) {

    public enum Answer { LIST, COUNT, AVERAGE, TOTAL, HIGHEST, LOWEST }

    public enum Operator { IS, IS_NOT, CONTAINS, MORE_THAN, AT_LEAST, LESS_THAN, AT_MOST, IS_EMPTY, IS_NOT_EMPTY }

    public record Condition(
            Field field,
            @JsonPropertyDescription("CONTAINS is for text. MORE_THAN, AT_LEAST, LESS_THAN and AT_MOST are for numbers and dates.")
            Operator operator,
            @JsonPropertyDescription("Several values with IS mean any of them, and with IS_NOT none of them. One value for the rest, and none for IS_EMPTY and IS_NOT_EMPTY. Dates are YYYY-MM-DD and numbers are plain digits.")
            List<String> values) {}
}
