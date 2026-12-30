package com.employeehrm.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Someone's own attendance today, where they work. `workedSeconds` includes the time since the last check-in while `working`. */
public record CheckInDto(LocalDate date, String status, boolean working, long workedSeconds, long fullDaySeconds, boolean halfDay, List<Times> times) {
    /** Without an `out` they are still checked in. */
    public record Times(@JsonFormat(pattern = "HH:mm") LocalTime in, @JsonFormat(pattern = "HH:mm") LocalTime out) {}
}
