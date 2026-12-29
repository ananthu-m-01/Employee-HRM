package com.employeehrm.service;

import com.employeehrm.dto.CalendarDayCount;
import com.employeehrm.dto.CalendarEntry;
import com.employeehrm.exception.InvalidRequestException;
import com.employeehrm.repository.CalendarRepository;
import com.employeehrm.security.SignedIn;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CalendarService {
    private static final int LONGEST = 62;

    private final CalendarRepository calendar;

    CalendarService(CalendarRepository calendar) {
        this.calendar = calendar;
    }

    public List<CalendarDayCount> counts(LocalDate from, LocalDate to, SignedIn signedIn) {
        long days = ChronoUnit.DAYS.between(from, to);
        if (days < 0 || days > LONGEST) throw new InvalidRequestException("to", "Choose up to two months.");
        return calendar.countByDay(from, to, signedIn.countryFilter());
    }

    public List<CalendarEntry> day(LocalDate day, Set<String> types, int limit, SignedIn signedIn) {
        return calendar.findOnDay(day, types, Math.clamp(limit, 1, 1000), signedIn.countryFilter());
    }
}
