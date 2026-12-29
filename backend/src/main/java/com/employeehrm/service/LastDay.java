package com.employeehrm.service;

import com.employeehrm.repository.EmployeeRepository;
import java.time.LocalDate;
import org.springframework.stereotype.Component;

/** Logins work up to and including someone's last working day, by this server's date. */
@Component
public class LastDay {
    private final EmployeeRepository employees;

    LastDay(EmployeeRepository employees) {
        this.employees = employees;
    }

    /** `employeeId` is null for an HR account without an employee record, which never ends. */
    public boolean hasPassed(Long employeeId) {
        return employeeId != null && employees.existsByIdAndLastDayBefore(employeeId, LocalDate.now());
    }
}
