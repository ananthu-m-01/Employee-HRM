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

    LoginService(AccountRepository accounts, EmployeeRepository employees, PasswordEncoder passwords, LastDay lastDay) {
        this.accounts = accounts;
        this.employees = employees;
        this.passwords = passwords;
        this.lastDay = lastDay;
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
        refuseHr(employeeId, signedIn);
        if (signedIn.isLimited() && !Roles.EMPLOYEE.equals(data.role())) throw new InvalidRequestException("role", "Only HR for all countries can give someone HR access.");
        if (lastDay.hasPassed(employeeId)) throw new InvalidRequestException("role", "Their last working day has passed, so a login wouldn’t work.");
        Account account = accounts.findByEmployeeId(employeeId).orElseGet(() -> new Account(employeeId, employee.getName(), employee.getEmail()));
        String password = TemporaryPassword.next();
        account.setRole(data.role());
        account.setPassword(passwords.encode(password), true);
        accounts.saveAndFlush(account);
        return new TemporaryLoginDto(account.getEmail(), password);
    }

    public void remove(Long employeeId, SignedIn signedIn) {
        refuseOwn(employeeId, signedIn);
        reached(employees.findById(employeeId), signedIn);
        refuseHr(employeeId, signedIn);
        accounts.findByEmployeeId(employeeId).ifPresent(accounts::delete);
    }

    /** Someone outside their reach looks the same as someone who doesn't exist. */
    private static Employee reached(Optional<Employee> employee, SignedIn signedIn) {
        return employee.filter(signedIn::mayActFor).orElseThrow(() -> new NotFoundException("This employee"));
    }

    /** Otherwise HR for one country could take over a login that reaches every country. */
    private void refuseHr(Long employeeId, SignedIn signedIn) {
        if (signedIn.isLimited() && accounts.findByEmployeeId(employeeId).filter(account -> Roles.HR.equals(account.getRole())).isPresent()) {
            throw new InvalidRequestException("role", "This person has HR access, so only HR for all countries can change their login.");
        }
    }

    /** Otherwise the last person in HR could lock everyone out. */
    private static void refuseOwn(Long employeeId, SignedIn signedIn) {
        if (employeeId.equals(signedIn.employeeId())) throw new InvalidRequestException("role", "You can’t change your own login here.");
    }
}
