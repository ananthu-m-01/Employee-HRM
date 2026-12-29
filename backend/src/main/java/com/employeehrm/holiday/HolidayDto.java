package com.employeehrm.holiday;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** `country` is empty when a holiday applies everywhere. */
public record HolidayDto(
        Long id,
        @NotBlank(message = "Enter the holiday’s name.") @Size(max = 60, message = "Use 60 characters or fewer.") String name,
        @NotNull(message = "Choose a date.") LocalDate date,
        boolean yearly,
        @NotNull(message = "Choose where it applies.") @Size(max = 80, message = "Use 80 characters or fewer.") String country) {}
