package com.employeehrm.dto;

import com.employeehrm.model.LeaveRequest;
import java.time.LocalDate;

/** A leave request with whose it is, so the app never needs the whole employee list to show it. `hr` is set for people with HR access. */
public record LeaveView(Long id, Long employeeId, String kind, LocalDate from, LocalDate to, String status, String reason, String name, String department, String country, boolean hr) {
    public LeaveView(LeaveRequest request, String name, String department, String country, boolean hr) {
        this(request.getId(), request.getEmployeeId(), request.getKind(), request.getFrom(), request.getTo(), request.getStatus(), request.getReason(), name, department, country, hr);
    }
}
