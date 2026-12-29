package com.employeehrm.service;

import com.employeehrm.dto.CompOffDto;
import com.employeehrm.dto.LeaveBalances;
import com.employeehrm.dto.LeaveBalances.Balance;
import com.employeehrm.exception.InvalidRequestException;
import com.employeehrm.exception.NotFoundException;
import com.employeehrm.model.Account;
import com.employeehrm.model.Employee;
import com.employeehrm.model.Holiday;
import com.employeehrm.model.LeaveRequest;
import com.employeehrm.model.LeaveType;
import com.employeehrm.repository.AccountRepository;
import com.employeehrm.repository.CompOffRepository;
import com.employeehrm.repository.EmployeeRepository;
import com.employeehrm.repository.HolidayRepository;
import com.employeehrm.repository.LeaveRepository;
import com.employeehrm.repository.LeaveTypeRepository;
import com.employeehrm.security.SignedIn;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** How much of each kind of leave people can take in a year, and how much they have. */
@Service
@Transactional
public class LeaveBalanceService {
    private final LeaveTypeRepository types;
    private final CompOffRepository compOff;
    private final LeaveRepository requests;
    private final EmployeeRepository employees;
    private final HolidayRepository holidays;
    private final AccountRepository accounts;
    private final HrGuard guard;

    LeaveBalanceService(LeaveTypeRepository types, CompOffRepository compOff, LeaveRepository requests, EmployeeRepository employees, HolidayRepository holidays, AccountRepository accounts, HrGuard guard) {
        this.types = types;
        this.compOff = compOff;
        this.requests = requests;
        this.employees = employees;
        this.holidays = holidays;
        this.accounts = accounts;
        this.guard = guard;
    }

    /** Your own when `employeeId` is left out. */
    @Transactional(readOnly = true)
    public LeaveBalances find(Long employeeId, int year, SignedIn signedIn) {
        if (year < 2000 || year > 2100) throw new InvalidRequestException("year", "Choose a year between 2000 and 2100.");
        Long wanted = employeeId == null ? signedIn.employeeId() : employeeId;
        if (wanted == null) return withoutRecord(accounts.findById(signedIn.accountId()).map(Account::getGender).orElse(null), year);
        Employee employee = employees.findById(wanted)
                .filter(signedIn::mayActFor)
                .orElseThrow(() -> new NotFoundException("This employee"));
        return forOne(employee, year);
    }

    public LeaveBalances setCompOff(CompOffDto data, SignedIn signedIn) {
        Employee employee = employees.findForUpdate(data.employeeId()).filter(signedIn::mayActFor).orElseThrow(() -> new NotFoundException("This employee"));
        if (data.employeeId().equals(signedIn.employeeId())) throw new InvalidRequestException("days", "You can’t set your own comp off.");
        guard.check(data.employeeId(), signedIn, "days", "comp off");
        Balance now = forOne(employee, data.year()).balances().stream().filter(balance -> LeaveType.COMP_OFF.equals(balance.kind())).findFirst().orElseThrow();
        int booked = now.taken() + now.waiting();
        if (data.days() < booked) throw new InvalidRequestException("days", employee.getName() + " has already used or asked for " + booked + ". Enter at least that many.");
        compOff.save(employee.getId(), data.year(), data.days());
        return forOne(employee, data.year());
    }

    private LeaveBalances forOne(Employee employee, int year) {
        List<Holiday> days = holidays.findFor(employee.getCountry());
        List<LeaveRequest> booked = requests.findByEmployeeIdAndStatusNot(employee.getId(), LeaveRequest.DECLINED);
        List<LeaveRequest> approved = booked.stream().filter(request -> LeaveRequest.APPROVED.equals(request.getStatus())).toList();
        return new LeaveBalances(year, employee.getId(), types.findAllByOrderById().stream()
                .filter(type -> type.isFor(employee.getGender()))
                .map(type -> {
                    int total = LeaveRules.total(type, employee.getStart(), year, compOff.find(employee.getId(), year));
                    int used = LeaveRules.daysUsed(type, employee.getLeaveTaken(), year, booked, days);
                    int taken = LeaveRules.daysUsed(type, employee.getLeaveTaken(), year, approved, days);
                    return new Balance(type.getName(), total, taken, used - taken, Math.max(0, total - used), type.isCalendarDays());
                })
                .toList());
    }

    /** For HR logins that aren't linked to an employee, such as the first one. They can't take leave here. */
    private LeaveBalances withoutRecord(String gender, int year) {
        return new LeaveBalances(year, null, types.findAllByOrderById().stream()
                .filter(type -> type.isFor(gender))
                .map(type -> new Balance(type.getName(), type.getDays(), 0, 0, type.getDays(), type.isCalendarDays()))
                .toList());
    }
}
