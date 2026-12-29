package com.employeehrm.account;

/** Who is making the request. */
public record SignedIn(Long accountId, Long employeeId, boolean isHr) {
    /** HR may act for anyone, everyone else only for themselves. */
    public boolean mayActFor(Long id) {
        return isHr || id.equals(employeeId);
    }
}
