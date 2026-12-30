package com.employeehrm.service;

import com.employeehrm.dto.AttendanceDay;
import com.employeehrm.dto.CheckInDto;
import com.employeehrm.dto.CheckInDto.Times;
import com.employeehrm.exception.InvalidRequestException;
import com.employeehrm.exception.NotFoundException;
import com.employeehrm.model.Employee;
import com.employeehrm.repository.AttendanceRepository;
import com.employeehrm.repository.AttendanceRepository.Day;
import com.employeehrm.repository.AttendanceRepository.Stretch;
import com.employeehrm.repository.EmployeeRepository;
import com.employeehrm.security.SignedIn;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Checking in and out by the server's clock, and who did on a day, for the people HR reaches. */
@Service
@Transactional(readOnly = true)
public class AttendanceService {
    private static final Set<String> STATUSES = Set.of("", "On time", "Late", "Absent", AttendanceRepository.HALF_DAY);
    /** Anyone who works less than this has a half day. */
    static final Duration FULL_DAY = Duration.ofHours(6);

    private final AttendanceRepository attendance;
    private final EmployeeRepository employees;
    private final Clock clock;

    AttendanceService(AttendanceRepository attendance, EmployeeRepository employees, Clock clock) {
        this.attendance = attendance;
        this.employees = employees;
        this.clock = clock;
    }

    public CheckInDto today(SignedIn signedIn) {
        Employee employee = employees.findById(self(signedIn)).orElseThrow(() -> new NotFoundException("This employee"));
        return onDay(employee, now());
    }

    /** Any number of times a day. Only the first one decides whether they were late. */
    @Transactional
    public CheckInDto checkIn(SignedIn signedIn) {
        Employee employee = hold(signedIn);
        Instant now = now();
        LocalDateTime local = LocalDateTime.ofInstant(now, TimeZones.of(employee.getLocation()));
        LocalDate day = local.toLocalDate();
        if (day.isBefore(employee.getStart())) throw new InvalidRequestException("checkIn", "You can check in from your first day.");
        Day before = attendance.findDay(employee.getId(), day).orElse(null);
        if (isWorking(before)) throw new InvalidRequestException("checkIn", "You’re already checked in.");
        // Whole minutes, so 09:20 lasts until 09:21.
        if (before == null || before.checkIn() == null) attendance.start(employee.getId(), day, local.toLocalTime().truncatedTo(ChronoUnit.MINUTES));
        else attendance.save(employee.getId(), day, null, before.workedSeconds(), false);
        attendance.addStretch(employee.getId(), day, now);
        return onDay(employee, now);
    }

    @Transactional
    public CheckInDto checkOut(SignedIn signedIn) {
        Employee employee = hold(signedIn);
        Instant now = now();
        LocalDateTime local = LocalDateTime.ofInstant(now, TimeZones.of(employee.getLocation()));
        LocalDate day = local.toLocalDate();
        Day before = attendance.findDay(employee.getId(), day).orElse(null);
        if (!isWorking(before)) throw new InvalidRequestException("checkOut", "You aren’t checked in.");
        Instant since = since(employee, day, before);
        if (!now.isAfter(since)) throw new InvalidRequestException("checkOut", "You’ve only just checked in. Try again in a second.");
        long worked = before.workedSeconds() + Duration.between(since, now).toSeconds();
        attendance.endStretch(employee.getId(), day, now);
        attendance.save(employee.getId(), day, local.toLocalTime(), worked, worked < FULL_DAY.toSeconds());
        return onDay(employee, now);
    }

    private CheckInDto onDay(Employee employee, Instant now) {
        ZoneId zone = TimeZones.of(employee.getLocation());
        LocalDate day = LocalDate.ofInstant(now, zone);
        Day saved = attendance.findDay(employee.getId(), day).orElse(null);
        if (saved == null || saved.checkIn() == null) return new CheckInDto(day, null, false, 0, FULL_DAY.toSeconds(), false, List.of());
        boolean working = isWorking(saved);
        long worked = saved.workedSeconds() + (working ? Math.max(0, Duration.between(since(employee, day, saved), now).toSeconds()) : 0);
        List<Times> times = attendance.findStretches(employee.getId(), day).stream()
                .map(stretch -> new Times(LocalTime.ofInstant(stretch.in(), zone), stretch.out() == null ? null : LocalTime.ofInstant(stretch.out(), zone))).toList();
        return new CheckInDto(day, saved.status(), working, worked, FULL_DAY.toSeconds(), saved.halfDay(),
                times.isEmpty() ? List.of(new Times(saved.checkIn(), saved.checkOut())) : times);
    }

    private static boolean isWorking(Day day) {
        return day != null && day.checkIn() != null && day.checkOut() == null;
    }

    /** When they last checked in. Days begun before each time was kept only have the check-in itself. */
    private Instant since(Employee employee, LocalDate day, Day saved) {
        return attendance.findStretches(employee.getId(), day).stream().filter(stretch -> stretch.out() == null).findFirst().map(Stretch::in)
                .orElseGet(() -> day.atTime(saved.checkIn()).atZone(TimeZones.of(employee.getLocation())).toInstant());
    }

    /** Pressing the button twice at once must not check someone in twice. */
    private Employee hold(SignedIn signedIn) {
        return employees.findForUpdate(self(signedIn)).orElseThrow(() -> new NotFoundException("This employee"));
    }

    private static Long self(SignedIn signedIn) {
        if (signedIn.employeeId() == null) throw new InvalidRequestException("employee", "This login isn’t linked to an employee.");
        return signedIn.employeeId();
    }

    private Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.SECONDS);
    }

    public AttendanceDay find(LocalDate day, String name, String status, int limit, SignedIn signedIn) {
        if (!STATUSES.contains(status)) throw new InvalidRequestException("status", "Choose a status from the list.");
        String text = name.isBlank() ? "" : "%" + name.trim().toLowerCase(Locale.ROOT).replaceAll("[!%_]", "!$0") + "%";
        var counts = attendance.countByStatus(day, signedIn.countryFilter(), text);
        long onTime = counts.getOrDefault("On time", 0L);
        long late = counts.getOrDefault("Late", 0L);
        long absent = counts.getOrDefault("Absent", 0L);
        long total = status.isEmpty() ? onTime + late + absent : counts.getOrDefault(status, 0L);
        var items = attendance.find(day, signedIn.countryFilter(), text, status, Math.clamp(limit, 1, 1000));
        return new AttendanceDay(day, items, total, onTime, late, absent, counts.getOrDefault(AttendanceRepository.HALF_DAY, 0L));
    }
}
