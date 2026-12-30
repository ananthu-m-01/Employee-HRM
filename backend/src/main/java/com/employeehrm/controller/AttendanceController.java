package com.employeehrm.controller;

import com.employeehrm.dto.AttendanceDay;
import com.employeehrm.dto.CheckInDto;
import com.employeehrm.security.SignedIn;
import com.employeehrm.service.AttendanceService;
import java.time.LocalDate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Everyone's check-in and check-out times for HR, and checking yourself in and out. The browser never sends a time. */
@RestController
@RequestMapping("/api/attendance")
class AttendanceController {
    private final AttendanceService attendance;

    AttendanceController(AttendanceService attendance) {
        this.attendance = attendance;
    }

    @GetMapping
    AttendanceDay find(
            @RequestParam LocalDate date, @RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "100") int limit, @AuthenticationPrincipal SignedIn signedIn) {
        return attendance.find(date, q, status, limit, signedIn);
    }

    @GetMapping("/today")
    CheckInDto today(@AuthenticationPrincipal SignedIn signedIn) {
        return attendance.today(signedIn);
    }

    @PostMapping("/check-in")
    CheckInDto checkIn(@AuthenticationPrincipal SignedIn signedIn) {
        return attendance.checkIn(signedIn);
    }

    @PostMapping("/check-out")
    CheckInDto checkOut(@AuthenticationPrincipal SignedIn signedIn) {
        return attendance.checkOut(signedIn);
    }
}
