package com.employeehrm.dto;

/** What to look for. Empty text matches everyone. */
public record EmployeeSearch(String text, String department, String type, String sort, boolean descending, int limit) {}
