package com.employeehrm.service;

import com.employeehrm.dto.LeaveView;
import com.employeehrm.model.Holiday;
import com.employeehrm.model.LeaveRequest;
import com.employeehrm.model.LeaveType;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** All leave and holidays read once, for reports that go through everyone. */
public final class LeaveBook {
    private final List<LeaveView> all;
    private final Map<Long, List<LeaveRequest>> byEmployee;
    private final List<Holiday> holidays;
    private final Map<String, List<Holiday>> byCountry = new HashMap<>();
    private final Map<Long, String> countries = new HashMap<>();
    private final Map<String, LeaveType> types;

    public record Balance(int allowance, int used, int left) {}

    LeaveBook(List<LeaveView> all, List<LeaveRequest> requests, List<Holiday> holidays, List<LeaveType> types) {
        this.all = all;
        all.forEach(request -> countries.put(request.employeeId(), request.country()));
        this.holidays = holidays;
        this.types = types.stream().collect(Collectors.toMap(LeaveType::getName, type -> type));
        byEmployee = requests.stream().filter(request -> !LeaveRequest.DECLINED.equals(request.getStatus())).collect(Collectors.groupingBy(request -> request.getEmployeeId()));
    }

    public List<LeaveView> all() {
        return all;
    }

    /** Annual leave. */
    public Balance balance(Long employeeId, LocalDate start, int leaveTaken, int year) {
        LeaveType annual = types.get(LeaveRequest.ANNUAL);
        int allowance = LeaveRules.total(annual, start, year, 0);
        int used = LeaveRules.daysUsed(annual, leaveTaken, year, byEmployee.getOrDefault(employeeId, List.of()), holidaysIn(countries.get(employeeId)));
        return new Balance(allowance, used, Math.max(0, allowance - used));
    }

    public boolean isAway(Long employeeId, LocalDate day) {
        return byEmployee.getOrDefault(employeeId, List.of()).stream()
                .anyMatch(request -> LeaveRequest.APPROVED.equals(request.getStatus()) && !request.getFrom().isAfter(day) && !request.getTo().isBefore(day));
    }

    public int days(LeaveView request) {
        return LeaveRules.days(types.get(request.kind()), request.from(), request.to(), holidaysIn(request.country()));
    }

    private List<Holiday> holidaysIn(String country) {
        return byCountry.computeIfAbsent(country, where -> holidays.stream().filter(holiday -> holiday.appliesIn(where)).toList());
    }
}
