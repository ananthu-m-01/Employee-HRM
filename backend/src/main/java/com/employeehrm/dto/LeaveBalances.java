package com.employeehrm.dto;

import java.util.List;

/** One person's leave for a year. `employeeId` is left out for HR who have no employee record. */
public record LeaveBalances(int year, Long employeeId, List<Balance> balances) {
    /** `total` is the most one person can take. `waiting` is asked for but not decided, so `left` is what can still be asked for. */
    public record Balance(String kind, int total, int taken, int waiting, int left, boolean calendarDays) {}
}
