package com.employeehrm.controller;

import com.employeehrm.dto.LeaveDto;
import com.employeehrm.dto.LeaveView;
import com.employeehrm.security.SignedIn;
import com.employeehrm.service.LeaveService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/leave-requests")
class LeaveController {
    private final LeaveService leave;

    LeaveController(LeaveService leave) {
        this.leave = leave;
    }

    @GetMapping
    List<LeaveView> all(@AuthenticationPrincipal SignedIn signedIn) {
        return leave.all(signedIn);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    LeaveView add(@Valid @RequestBody LeaveDto data, @AuthenticationPrincipal SignedIn signedIn) {
        return leave.add(data, signedIn);
    }

    @PutMapping("/{id}/status")
    LeaveView decide(@PathVariable Long id, @Valid @RequestBody LeaveDto.Decision decision, @AuthenticationPrincipal SignedIn signedIn) {
        return leave.decide(id, decision, signedIn);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long id, @AuthenticationPrincipal SignedIn signedIn) {
        leave.delete(id, signedIn);
    }
}
