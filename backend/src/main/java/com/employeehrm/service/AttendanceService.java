package com.employeehrm.service;

import com.employeehrm.dto.AttendanceDay;
import com.employeehrm.exception.InvalidRequestException;
import com.employeehrm.repository.AttendanceRepository;
import com.employeehrm.security.SignedIn;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Who checked in and out on a day, for the people HR reaches. */
@Service
@Transactional(readOnly = true)
public class AttendanceService {
    private static final Set<String> STATUSES = Set.of("", "On time", "Late", "Absent");

    private final AttendanceRepository attendance;

    AttendanceService(AttendanceRepository attendance) {
        this.attendance = attendance;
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
        return new AttendanceDay(day, items, total, onTime, late, absent);
    }
}
