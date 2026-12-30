package com.employeehrm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** A question from HR in their own words. */
public record QuestionDto(@NotBlank(message = "Type a question.") @Size(max = 500, message = "Use 500 characters or fewer.") String question) {}
