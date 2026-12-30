package com.employeehrm.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** One day's attendance. `total` counts everyone who matches, not only the ones sent; the other counts leave out the status filter. */
public record AttendanceDay(LocalDate date, List<Entry> items, long total, long onTime, long late, long absent, long halfDay) {
    /** Without a `checkIn` they were absent. `workedSeconds` leaves out time since the last check-in. */
    public record Entry(long employeeId, String name, String department, LocalDate date,
            @JsonFormat(pattern = "HH:mm") LocalTime checkIn, @JsonFormat(pattern = "HH:mm") LocalTime checkOut, String status,
            Long workedSeconds, boolean halfDay) {}
}
