package com.employeehrm.controller;

import com.employeehrm.dto.CompOffDto;
import com.employeehrm.dto.LeaveBalances;
import com.employeehrm.security.SignedIn;
import com.employeehrm.service.LeaveBalanceService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/leaves")
class LeaveBalanceController {
    private final LeaveBalanceService balances;

    LeaveBalanceController(LeaveBalanceService balances) {
        this.balances = balances;
    }

    /** Your own, or for HR someone they reach. */
    @GetMapping
    LeaveBalances find(@RequestParam(required = false) Long employeeId, @RequestParam(required = false) Integer year, @AuthenticationPrincipal SignedIn signedIn) {
        return balances.find(employeeId, year == null ? LocalDate.now().getYear() : year, signedIn);
    }

    @PutMapping("/comp-off")
    LeaveBalances setCompOff(@Valid @RequestBody CompOffDto data, @AuthenticationPrincipal SignedIn signedIn) {
        return balances.setCompOff(data, signedIn);
    }
}
