package com.employeehrm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NewPasswordDto(
        @NotBlank(message = "Enter your current password.") @Size(max = 200, message = "Use 200 characters or fewer.") String current,
        @NotBlank(message = "Enter a new password.") @Size(min = 10, max = 200, message = "Use at least 10 characters.") String next) {}
