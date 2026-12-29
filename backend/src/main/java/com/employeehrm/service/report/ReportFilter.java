package com.employeehrm.service.report;

import java.time.LocalDate;

/** An empty country or department means all of them. */
public record ReportFilter(String country, String department, LocalDate from, LocalDate to) {}
