package com.employeehrm.dto;

import com.employeehrm.model.LeaveRequest;
import java.time.LocalDate;

/** A leave request with whose it is, so the app never needs the whole employee list to show it. */
public record LeaveView(Long id, Long employeeId, String kind, LocalDate from, LocalDate to, String status, String reason, String name, String department) {
    public LeaveView(LeaveRequest request, String name, String department) {
        this(request.getId(), request.getEmployeeId(), request.getKind(), request.getFrom(), request.getTo(), request.getStatus(), request.getReason(), name, department);
    }
}
