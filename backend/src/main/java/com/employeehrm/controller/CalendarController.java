package com.employeehrm.controller;

import com.employeehrm.dto.CalendarDayCount;
import com.employeehrm.dto.CalendarEntry;
import com.employeehrm.security.SignedIn;
import com.employeehrm.service.CalendarService;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** How many people have something on each day, and who they are. */
@RestController
@RequestMapping("/api/calendar")
class CalendarController {
    private final CalendarService calendar;

    CalendarController(CalendarService calendar) {
        this.calendar = calendar;
    }

    @GetMapping
    List<CalendarDayCount> counts(@RequestParam LocalDate from, @RequestParam LocalDate to, @AuthenticationPrincipal SignedIn signedIn) {
        return calendar.counts(from, to, signedIn);
    }

    @GetMapping("/{day}")
    List<CalendarEntry> day(@PathVariable LocalDate day, @RequestParam Set<String> types, @RequestParam(defaultValue = "50") int limit, @AuthenticationPrincipal SignedIn signedIn) {
        return calendar.day(day, types, limit, signedIn);
    }
}
