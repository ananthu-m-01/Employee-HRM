package com.employeehrm.dto;

import java.time.LocalDate;

/** `employees` is how many people they look after. `country` and `reportsTo` are left out for the global head. */
public record HrLeadDto(Long id, String name, String email, String title, String country, String city, LocalDate start, String reportsTo, long employees) {}
