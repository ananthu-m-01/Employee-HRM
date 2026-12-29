package com.employeehrm.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CompOffDto(
        @NotNull(message = "Choose who the comp off is for.") Long employeeId,
        @NotNull(message = "Choose a year.") @Min(value = 2000, message = "Choose a year from 2000.") @Max(value = 2100, message = "Choose a year up to 2100.") Integer year,
        @NotNull(message = "Enter a number of days.") @Min(value = 0, message = "Enter zero or more days.") @Max(value = 366, message = "Enter 366 days or fewer.") Integer days) {}
