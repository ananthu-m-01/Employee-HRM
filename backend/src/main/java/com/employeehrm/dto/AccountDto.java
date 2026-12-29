package com.employeehrm.dto;

/** `country` is the only one an HR login reaches. It is left out when there is no limit. */
public record AccountDto(Long id, Long employeeId, String name, String email, String role, boolean temporaryPassword, String country) {}
