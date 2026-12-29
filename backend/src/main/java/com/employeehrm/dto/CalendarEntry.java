package com.employeehrm.dto;

import java.time.LocalDate;

public record CalendarEntry(String type, Long employeeId, String name, String title, LocalDate start) {}
