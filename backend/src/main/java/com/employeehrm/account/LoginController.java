package com.employeehrm.account;

import com.employeehrm.common.InvalidRequestException;
import com.employeehrm.common.NotFoundException;
import com.employeehrm.employee.Employee;
import com.employeehrm.employee.EmployeeRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.security.SecureRandom;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** HR giving employees a login, and taking it away. */
@RestController
@RequestMapping("/api/employees/{employeeId}/login")
@Transactional
class LoginController {
    private static final String LETTERS = "abcdefghjkmnpqrstuvwxyz23456789"; // none that look alike
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AccountRepository accounts;
    private final EmployeeRepository employees;
    private final PasswordEncoder passwords;

    /** `role` is left out when the employee has no login. */
    record LoginDto(String role, boolean temporaryPassword) {}

    record NewLogin(@NotNull(message = "Choose what they can do.") @Pattern(regexp = "HR|EMPLOYEE", message = "Choose HR or Employee.") String role) {}

    /** The only time the password can be read; afterwards only its hash exists. */
    record TemporaryLogin(String email, String password) {}

    LoginController(AccountRepository accounts, EmployeeRepository employees, PasswordEncoder passwords) {
        this.accounts = accounts;
        this.employees = employees;
        this.passwords = passwords;
    }

    @GetMapping
    @Transactional(readOnly = true)
    LoginDto find(@PathVariable Long employeeId) {
        return accounts.findByEmployeeId(employeeId).map(account -> new LoginDto(account.role, account.temporaryPassword)).orElse(new LoginDto(null, false));
    }

    /** Creates the login, or replaces its password and role. */
    @PostMapping
    TemporaryLogin create(@PathVariable Long employeeId, @Valid @RequestBody NewLogin data, @AuthenticationPrincipal SignedIn signedIn) {
        refuseOwn(employeeId, signedIn);
        Employee employee = employees.findForUpdate(employeeId).orElseThrow(() -> new NotFoundException("This employee"));
        Account account = accounts.findByEmployeeId(employeeId).orElseGet(() -> new Account(employeeId, employee.getName(), employee.getEmail()));
        String password = temporaryPassword();
        account.role = data.role();
        account.setPassword(passwords.encode(password), true);
        accounts.saveAndFlush(account);
        return new TemporaryLogin(account.email, password);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(@PathVariable Long employeeId, @AuthenticationPrincipal SignedIn signedIn) {
        refuseOwn(employeeId, signedIn);
        accounts.findByEmployeeId(employeeId).ifPresent(accounts::delete);
    }

    /** Otherwise the last person in HR could lock everyone out. */
    private static void refuseOwn(Long employeeId, SignedIn signedIn) {
        if (employeeId.equals(signedIn.employeeId())) throw new InvalidRequestException("role", "You can’t change your own login here.");
    }

    /** Such as k7pm-x3qd-9war-h5tn. */
    private static String temporaryPassword() {
        StringBuilder password = new StringBuilder();
        for (int i = 0; i < 16; i++) {
            if (i > 0 && i % 4 == 0) password.append('-');
            password.append(LETTERS.charAt(RANDOM.nextInt(LETTERS.length())));
        }
        return password.toString();
    }
}
