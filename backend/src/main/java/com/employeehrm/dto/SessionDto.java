package com.employeehrm.dto;

/** `account` is left out when nobody is signed in. */
public record SessionDto(AccountDto account) {}
