package com.employeehrm.service.ask;

import java.time.LocalDate;
import java.util.List;

/** Turns a question into a plan. */
public interface QuestionReader {
    QuestionPlan read(String question, LocalDate today, List<String> countries, List<String> departments);
}
