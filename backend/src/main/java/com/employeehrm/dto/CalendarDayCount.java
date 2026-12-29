package com.employeehrm.dto;

import java.time.LocalDate;

/** `name` is one of the people, for days that only have one. */
public record CalendarDayCount(LocalDate day, String type, int count, String name) {}
