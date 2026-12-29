package com.employeehrm.service.report;

import java.time.DayOfWeek;
import java.time.LocalDate;

/** Made-up attendance, the same as each person's panel shows (getPersonAttendance in frontend/src/data/attendance.js). */
final class SampleAttendance {
    private static final int DAYS = 10;

    record Days(int onTime, int late, int absent, int onLeave) {}

    interface Leave {
        boolean isAway(LocalDate day);
    }

    private SampleAttendance() {}

    static Days last(long employeeId, LocalDate start, LocalDate today, Leave leave) {
        int[] found = new int[4];
        int total = 0;
        for (LocalDate day = today; total < DAYS && !day.isBefore(start); day = day.minusDays(1)) {
            if (day.getDayOfWeek() == DayOfWeek.SATURDAY || day.getDayOfWeek() == DayOfWeek.SUNDAY) continue;
            double roll = roll(employeeId * 7919 + day.toEpochDay());
            found[leave.isAway(day) ? 3 : roll < 0.05 ? 2 : roll < 0.17 ? 1 : 0]++;
            total++;
        }
        return new Days(found[0], found[1], found[2], found[3]);
    }

    private static double roll(long seed) {
        long state = seed;
        for (int i = 0; i < 3; i++) state = (state * 1664525 + 1013904223) % 4294967296L;
        return state / 4294967296.0;
    }
}
