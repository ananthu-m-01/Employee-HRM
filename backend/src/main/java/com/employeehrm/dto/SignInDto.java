package com.employeehrm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SignInDto(
        @NotBlank(message = "Enter your work email.") @Size(max = 200, message = "Use 200 characters or fewer.") String email,
        @NotBlank(message = "Enter your password.") @Size(max = 200, message = "Use 200 characters or fewer.") String password) {}
