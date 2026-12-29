package com.employeehrm.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record NewLoginDto(@NotNull(message = "Choose what they can do.") @Pattern(regexp = "HR|EMPLOYEE", message = "Choose HR or Employee.") String role) {}
