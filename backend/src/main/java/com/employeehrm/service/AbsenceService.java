package com.employeehrm.service;

import com.employeehrm.repository.AbsenceRepository;
import com.employeehrm.repository.HolidayRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Marks people absent, or as having worked half a day without checking out, for days that have ended where they work. Safe to run any number of times. */
@Service
@Transactional
public class AbsenceService {
    /** How far back to look, for days when the server was off and leave approved late. */
    private static final int DAYS_BACK = 31;
    private static final Logger LOG = LoggerFactory.getLogger(AbsenceService.class);

    private final AbsenceRepository absences;
    private final HolidayRepository holidays;
    private final Clock clock;

    AbsenceService(AbsenceRepository absences, HolidayRepository holidays, Clock clock) {
        this.absences = absences;
        this.holidays = holidays;
        this.clock = clock;
    }

    public void update() {
        int added = 0;
        int removed = 0;
        for (var place : absences.findPlaces()) {
            ZoneId zone = TimeZones.of(place.location());
            LocalDate today = LocalDate.ofInstant(clock.instant(), zone);
            var daysOff = holidays.findFor(place.country());
            Map<LocalDate, Instant> working = new LinkedHashMap<>();
            List<LocalDate> off = new ArrayList<>();
            for (LocalDate day = today.minusDays(DAYS_BACK); day.isBefore(today); day = day.plusDays(1)) {
                if (LeaveRules.workingDays(day, day, daysOff) == 1) working.put(day, day.atStartOfDay(zone).toInstant());
                else off.add(day);
            }
            removed += absences.remove(place.location(), today.minusDays(DAYS_BACK), today.minusDays(1), off);
            absences.endDays(place.location(), today.minusDays(DAYS_BACK), today.minusDays(1), AttendanceService.FULL_DAY.toSeconds());
            if (!working.isEmpty()) added += absences.add(place.location(), working);
        }
        if (added + removed > 0) LOG.info("Marked {} absences and took back {}", added, removed);
    }
}
