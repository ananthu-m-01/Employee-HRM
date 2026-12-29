package com.employeehrm.service;

import com.employeehrm.exception.InvalidRequestException;
import com.employeehrm.model.Employee;
import com.employeehrm.model.Holiday;
import com.employeehrm.model.LeaveRequest;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

/** The same rules the web app shows while a request is filled in (frontend/src/lib/leaveRules.js). */
final class LeaveRules {
    private static final int ANNUAL_DAYS = 25;
    /** An employee's `leaveTaken` covers this year, before the requests held here. */
    private static final int TRACKED_YEAR = 2026;
    private static final int LONGEST = 366;
    private static final DateTimeFormatter LONG_DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK);

    private LeaveRules() {}

    /** `others` are this person's other requests that haven't been declined. */
    static void check(LeaveRequest request, Employee employee, List<LeaveRequest> others, List<Holiday> holidays) {
        LocalDate from = request.getFrom();
        LocalDate to = request.getTo();
        if (from.isBefore(employee.getStart())) fail("from", employee.getName() + " starts on " + LONG_DATE.format(employee.getStart()) + ".");
        if (to.isBefore(from)) fail("to", "The last day is before the first day.");
        if (ChronoUnit.DAYS.between(from, to) > LONGEST) fail("to", "Leave can be up to a year long.");
        if (employee.getLastDay() != null && to.isAfter(employee.getLastDay())) {
            fail("to", employee.getName() + "’s last working day is " + LONG_DATE.format(employee.getLastDay()) + ".");
        }
        if (workingDays(from, to, holidays) == 0) fail("to", "These dates are all weekends or holidays.");
        if (others.stream().anyMatch(other -> !other.getFrom().isAfter(to) && !other.getTo().isBefore(from))) {
            fail("from", employee.getName() + " already has leave on some of these dates.");
        }
        if (!LeaveRequest.ANNUAL.equals(request.getKind())) return;
        for (int year = from.getYear(); year <= to.getYear(); year++) {
            int needed = daysInYear(request, year, holidays);
            int left = daysLeft(employee, year, others, holidays);
            if (needed > left) fail("kind", "This needs " + needed + " annual leave days from " + year + ", and only " + left + " can be used.");
        }
    }

    static int daysLeft(Employee employee, int year, List<LeaveRequest> requests, List<Holiday> holidays) {
        return Math.max(0, allowance(employee.getStart(), year) - daysUsed(employee.getLeaveTaken(), year, requests, holidays));
    }

    static int daysUsed(int leaveTaken, int year, List<LeaveRequest> requests, List<Holiday> holidays) {
        int booked = requests.stream().filter(request -> LeaveRequest.ANNUAL.equals(request.getKind())).mapToInt(request -> daysInYear(request, year, holidays)).sum();
        return booked + (year == TRACKED_YEAR ? leaveTaken : 0);
    }

    /** A full year is 25 days; people who start part-way through get a share of it, rounded up. */
    static int allowance(LocalDate start, int year) {
        if (start.getYear() > year) return 0;
        if (start.getYear() < year) return ANNUAL_DAYS;
        return Math.ceilDiv(ANNUAL_DAYS * (13 - start.getMonthValue()), 12);
    }

    static int workingDays(LocalDate from, LocalDate to, List<Holiday> holidays) {
        int total = 0;
        for (LocalDate day = from; !day.isAfter(to); day = day.plusDays(1)) {
            LocalDate current = day;
            boolean weekend = day.getDayOfWeek() == DayOfWeek.SATURDAY || day.getDayOfWeek() == DayOfWeek.SUNDAY;
            if (!weekend && holidays.stream().noneMatch(holiday -> holiday.fallsOn(current))) total++;
        }
        return total;
    }

    private static int daysInYear(LeaveRequest request, int year, List<Holiday> holidays) {
        LocalDate first = LocalDate.of(year, 1, 1);
        LocalDate last = LocalDate.of(year, 12, 31);
        return workingDays(request.getFrom().isAfter(first) ? request.getFrom() : first, request.getTo().isBefore(last) ? request.getTo() : last, holidays);
    }

    private static void fail(String field, String message) {
        throw new InvalidRequestException(field, message);
    }
}
