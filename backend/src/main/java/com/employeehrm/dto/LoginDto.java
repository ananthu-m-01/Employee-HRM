package com.employeehrm.dto;

/** `role` is left out when the employee has no login. `ended` means their last working day has passed. */
public record LoginDto(String role, boolean temporaryPassword, boolean ended) {}
