package com.employeehrm.service;

import com.employeehrm.dto.LoginDto;
import com.employeehrm.dto.NewLoginDto;
import com.employeehrm.dto.TemporaryLoginDto;
import com.employeehrm.exception.InvalidRequestException;
import com.employeehrm.exception.NotFoundException;
import com.employeehrm.model.Account;
import com.employeehrm.model.Employee;
import com.employeehrm.repository.AccountRepository;
import com.employeehrm.repository.EmployeeRepository;
import com.employeehrm.repository.HrTeamRepository;
import com.employeehrm.security.Roles;
import com.employeehrm.security.SignedIn;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** HR giving employees a login, and taking it away. */
@Service
@Transactional
public class LoginService {
    private final AccountRepository accounts;
    private final EmployeeRepository employees;
    private final PasswordEncoder passwords;
    private final LastDay lastDay;
    private final HrGuard guard;
    private final HrTeamRepository team;

    LoginService(AccountRepository accounts, EmployeeRepository employees, PasswordEncoder passwords, LastDay lastDay, HrGuard guard, HrTeamRepository team) {
        this.accounts = accounts;
        this.employees = employees;
        this.passwords = passwords;
        this.lastDay = lastDay;
        this.guard = guard;
        this.team = team;
    }

    @Transactional(readOnly = true)
    public LoginDto find(Long employeeId, SignedIn signedIn) {
        reached(employees.findById(employeeId), signedIn);
        boolean ended = lastDay.hasPassed(employeeId);
        return accounts.findByEmployeeId(employeeId).map(account -> new LoginDto(account.getRole(), account.isTemporaryPassword(), ended)).orElse(new LoginDto(null, false, ended));
    }

    /** Creates the login, or replaces its password and role. */
    public TemporaryLoginDto create(Long employeeId, NewLoginDto data, SignedIn signedIn) {
        refuseOwn(employeeId, signedIn);
        Employee employee = reached(employees.findForUpdate(employeeId), signedIn);
        guard.check(employeeId, signedIn, "role", "login");
        if (signedIn.isLimited() && !Roles.EMPLOYEE.equals(data.role())) throw new InvalidRequestException("role", "Only HR for all countries can give someone HR access.");
        if (lastDay.hasPassed(employeeId)) throw new InvalidRequestException("role", "Their last working day has passed, so a login wouldn’t work.");
        Account account = accounts.findByEmployeeId(employeeId).orElseGet(() -> new Account(employeeId, employee.getName(), employee.getEmail()));
        String password = TemporaryPassword.next();
        // A member of the HR team always gets their own country back, never every country.
        account.setRole(data.role(), Roles.HR.equals(data.role()) ? team.findByEmployeeId(employeeId).orElse(null) : null);
        account.setPassword(passwords.encode(password), true);
        accounts.saveAndFlush(account);
        return new TemporaryLoginDto(account.getEmail(), password);
    }

    public void remove(Long employeeId, SignedIn signedIn) {
        refuseOwn(employeeId, signedIn);
        reached(employees.findById(employeeId), signedIn);
        guard.check(employeeId, signedIn, "role", "login");
        accounts.findByEmployeeId(employeeId).ifPresent(accounts::delete);
    }

    /** Someone outside their reach looks the same as someone who doesn't exist. */
    private static Employee reached(Optional<Employee> employee, SignedIn signedIn) {
        return employee.filter(signedIn::mayActFor).orElseThrow(() -> new NotFoundException("This employee"));
    }

    /** Otherwise the last person in HR could lock everyone out. */
    private static void refuseOwn(Long employeeId, SignedIn signedIn) {
        if (employeeId.equals(signedIn.employeeId())) throw new InvalidRequestException("role", "You can’t change your own login here.");
    }
}
