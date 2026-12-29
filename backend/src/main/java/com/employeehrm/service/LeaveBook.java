package com.employeehrm.service;

import com.employeehrm.dto.LeaveView;
import com.employeehrm.model.Holiday;
import com.employeehrm.model.LeaveRequest;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** All leave and holidays read once, for reports that go through everyone. */
public final class LeaveBook {
    private final List<LeaveView> all;
    private final Map<Long, List<LeaveRequest>> byEmployee;
    private final List<Holiday> holidays;

    public record Balance(int allowance, int used, int left) {}

    LeaveBook(List<LeaveView> all, List<LeaveRequest> requests, List<Holiday> holidays) {
        this.all = all;
        this.holidays = holidays;
        byEmployee = requests.stream().filter(request -> !LeaveRequest.DECLINED.equals(request.getStatus())).collect(Collectors.groupingBy(request -> request.getEmployeeId()));
    }

    public List<LeaveView> all() {
        return all;
    }

    public Balance balance(Long employeeId, LocalDate start, int leaveTaken, int year) {
        int allowance = LeaveRules.allowance(start, year);
        int used = LeaveRules.daysUsed(leaveTaken, year, byEmployee.getOrDefault(employeeId, List.of()), holidays);
        return new Balance(allowance, used, Math.max(0, allowance - used));
    }

    public boolean isAway(Long employeeId, LocalDate day) {
        return byEmployee.getOrDefault(employeeId, List.of()).stream()
                .anyMatch(request -> LeaveRequest.APPROVED.equals(request.getStatus()) && !request.getFrom().isAfter(day) && !request.getTo().isBefore(day));
    }

    public int workingDays(LocalDate from, LocalDate to) {
        return LeaveRules.workingDays(from, to, holidays);
    }
}
