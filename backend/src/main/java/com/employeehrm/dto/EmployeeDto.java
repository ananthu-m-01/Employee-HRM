package com.employeehrm.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/** An employee as the web app sends and receives it. */
public record EmployeeDto(
        Long id,
        @NotBlank(message = "Enter their name.") @Size(max = 120, message = "Use 120 characters or fewer.") String name,
        @NotBlank(message = "Enter a work email.") @Email(message = "Enter an email like name@example.com.") @Size(max = 200, message = "Use 200 characters or fewer.") String email,
        @NotBlank(message = "Enter a job title.") @Size(max = 120, message = "Use 120 characters or fewer.") String title,
        @NotBlank(message = "Choose a department.") @Size(max = 80, message = "Use 80 characters or fewer.") String department,
        @NotBlank(message = "Choose a lead.") @Size(max = 120, message = "Use 120 characters or fewer.") String lead,
        @NotBlank(message = "Enter a location.") @Size(max = 120, message = "Use 120 characters or fewer.") String location,
        @NotNull(message = "Choose a contract.") @Pattern(regexp = "Permanent|Contract|Probation", message = "Choose a contract from the list.") String type,
        @NotNull(message = "Choose a working format.") @Pattern(regexp = "Office|Hybrid|Remote", message = "Choose a working format from the list.") String format,
        @NotNull(message = "Choose a status.") @Pattern(regexp = "Onboarding|Active|Offboarding", message = "Choose a status from the list.") String status,
        @NotNull(message = "Choose a start date.") LocalDate start,
        LocalDate lastDay,
        LocalDate birthday,
        @NotNull(message = "Enter their monthly pay.") @Positive(message = "Enter an amount above zero.") @Digits(integer = 10, fraction = 2, message = "Use up to 2 decimal places.") BigDecimal salary,
        @PositiveOrZero(message = "Leave taken can’t be below zero.") int leaveTaken,
        @Pattern(regexp = "Male|Female", message = "Choose a gender from the list.") String gender) {}
