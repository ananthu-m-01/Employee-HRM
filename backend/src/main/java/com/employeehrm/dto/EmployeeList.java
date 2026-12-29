package com.employeehrm.dto;

import java.util.List;

/** `total` counts everyone who matches, not only the ones sent. */
public record EmployeeList(List<EmployeeDto> items, long total) {}
