package com.employeehrm.security;

import com.employeehrm.model.Employee;

/** Who is making the request. `country` is the only one an HR login reaches, or null for no limit. */
public record SignedIn(Long accountId, Long employeeId, boolean isHr, String country) {
    /** HR may act for anyone they reach, everyone else only for themselves. */
    public boolean mayActFor(Employee employee) {
        return isHr ? country == null || country.equals(employee.getCountry()) : employee.getId().equals(employeeId);
    }

    public boolean isLimited() {
        return country != null;
    }

    /** For queries about many people: the country to look in, or empty for all of them. */
    public String countryFilter() {
        if (!isHr) throw new IllegalStateException("Only HR may look at other people");
        return country == null ? "" : country;
    }
}
