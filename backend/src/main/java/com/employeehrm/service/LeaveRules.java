package com.employeehrm.service;

import com.employeehrm.exception.InvalidRequestException;
import com.employeehrm.model.Employee;
import com.employeehrm.model.Holiday;
import com.employeehrm.model.LeaveRequest;
import com.employeehrm.model.LeaveType;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.function.IntUnaryOperator;

/** The same rules the web app shows while a request is filled in (frontend/src/lib/leaveRules.js). */
final class LeaveRules {
    /** An employee's `leaveTaken` covers this year, before the requests held here. */
    private static final int TRACKED_YEAR = 2026;
    private static final int LONGEST = 366;
    private static final DateTimeFormatter LONG_DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK);

    private LeaveRules() {}

    /** `type` is null for leave without a yearly limit. `compOff` gives what HR has set for a year. `others` are this person's other requests that haven't been declined. */
    static void check(LeaveRequest request, LeaveType type, Employee employee, IntUnaryOperator compOff, List<LeaveRequest> others, List<Holiday> holidays) {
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
        if (type == null) return; // unpaid, or a kind that is no longer offered
        if (!type.isFor(employee.getGender())) {
            fail("kind", employee.getGender() == null
                    ? "Add " + employee.getName() + "’s gender to their details before choosing " + type.getName().toLowerCase(Locale.ROOT) + "."
                    : type.getName() + " is only for " + type.getForGender().toLowerCase(Locale.ROOT) + " employees.");
        }
        for (int year = from.getYear(); year <= to.getYear(); year++) {
            int needed = daysInYear(type, from, to, year, holidays);
            int left = Math.max(0, total(type, employee.getStart(), year, compOff.applyAsInt(year)) - daysUsed(type, employee.getLeaveTaken(), year, others, holidays));
            if (needed > left) fail("kind", "This needs " + needed + " " + type.getName().toLowerCase(Locale.ROOT) + " days from " + year + ", and only " + left + " can be used.");
        }
    }

    /** The most someone can take in a year. Comp off is whatever HR has given them. */
    static int total(LeaveType type, LocalDate start, int year, int compOff) {
        if (start.getYear() > year) return 0;
        return type.isCompOff() ? compOff : type.getDays();
    }

    static int daysUsed(LeaveType type, int leaveTaken, int year, List<LeaveRequest> requests, List<Holiday> holidays) {
        int booked = requests.stream().filter(request -> type.getName().equals(request.getKind()))
                .mapToInt(request -> daysInYear(type, request.getFrom(), request.getTo(), year, holidays)).sum();
        return booked + takenBefore(type, leaveTaken, year);
    }

    /** What an employee's `leaveTaken` adds: annual leave, in the one year it covers. */
    static int takenBefore(LeaveType type, int leaveTaken, int year) {
        return LeaveRequest.ANNUAL.equals(type.getName()) && year == TRACKED_YEAR ? leaveTaken : 0;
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

    /** The days of this leave that fall in one year, counted the way this kind counts them. */
    static int daysInYear(LeaveType type, LocalDate from, LocalDate to, int year, List<Holiday> holidays) {
        LocalDate first = LocalDate.of(year, 1, 1);
        LocalDate last = LocalDate.of(year, 12, 31);
        return days(type, from.isAfter(first) ? from : first, to.isBefore(last) ? to : last, holidays);
    }

    static int days(LeaveType type, LocalDate from, LocalDate to, List<Holiday> holidays) {
        if (type != null && type.isCalendarDays()) return Math.max(0, (int) ChronoUnit.DAYS.between(from, to) + 1);
        return workingDays(from, to, holidays);
    }

    private static void fail(String field, String message) {
        throw new InvalidRequestException(field, message);
    }
}
