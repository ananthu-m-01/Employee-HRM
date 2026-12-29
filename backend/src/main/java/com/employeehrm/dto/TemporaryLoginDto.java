package com.employeehrm.dto;

/** The only time the password can be read; afterwards only its hash exists. */
public record TemporaryLoginDto(String email, String password) {}
