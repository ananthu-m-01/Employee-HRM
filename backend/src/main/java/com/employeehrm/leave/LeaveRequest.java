package com.employeehrm.leave;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "leave_requests")
class LeaveRequest {
    static final String ANNUAL = "Annual leave";
    static final String PENDING = "pending";
    static final String DECLINED = "declined";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    Long employeeId;
    String kind;
    @Column(name = "from_date")
    LocalDate from;
    @Column(name = "to_date")
    LocalDate to;
    String status;
    String reason;

    protected LeaveRequest() {}

    /** New requests always start as pending. */
    LeaveRequest(LeaveDto data) {
        employeeId = data.employeeId();
        kind = data.kind();
        from = data.from();
        to = data.to();
        status = PENDING;
        reason = data.reason() == null ? "" : data.reason().trim();
    }

    LeaveDto toDto() {
        return new LeaveDto(id, employeeId, kind, from, to, status, reason);
    }
}
