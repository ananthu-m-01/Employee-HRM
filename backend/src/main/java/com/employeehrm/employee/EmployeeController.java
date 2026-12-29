package com.employeehrm.employee;

import com.employeehrm.account.AccountRepository;
import com.employeehrm.account.SignedIn;
import com.employeehrm.common.InvalidRequestException;
import com.employeehrm.common.NotFoundException;
import jakarta.validation.Valid;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/employees")
@Transactional
class EmployeeController {
    private final EmployeeRepository employees;
    private final AccountRepository accounts;

    EmployeeController(EmployeeRepository employees, AccountRepository accounts) {
        this.employees = employees;
        this.accounts = accounts;
    }

    /** Employees get a list with only themselves in it. */
    @GetMapping
    @Transactional(readOnly = true)
    List<EmployeeDto> all(@AuthenticationPrincipal SignedIn signedIn) {
        List<Employee> visible = signedIn.isHr() ? employees.findAllByOrderById() : employees.findAllById(List.of(signedIn.employeeId()));
        return visible.stream().map(Employee::toDto).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    EmployeeDto add(@Valid @RequestBody EmployeeDto data) {
        return save(new Employee(), data);
    }

    @PutMapping("/{id}")
    EmployeeDto update(@PathVariable Long id, @Valid @RequestBody EmployeeDto data) {
        return save(employees.findForUpdate(id).orElseThrow(() -> new NotFoundException("This employee")), data);
    }

    /** Also removes their leave requests and login. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long id, @AuthenticationPrincipal SignedIn signedIn) {
        if (id.equals(signedIn.employeeId())) throw new InvalidRequestException("id", "You can’t remove yourself.");
        employees.delete(employees.findById(id).orElseThrow(() -> new NotFoundException("This employee")));
    }

    private EmployeeDto save(Employee employee, EmployeeDto data) {
        Map<String, String> errors = new LinkedHashMap<>();
        employees.findByEmail(Employee.cleanEmail(data.email()))
                .filter(other -> !other.getId().equals(employee.getId()))
                .ifPresent(other -> errors.put("email", "Someone else already uses this email."));
        accounts.findByEmail(Employee.cleanEmail(data.email()))
                .filter(account -> account.getEmployeeId() == null || !account.getEmployeeId().equals(employee.getId()))
                .ifPresent(account -> errors.putIfAbsent("email", "Someone else already signs in with this email."));
        if (data.birthday() != null && !data.birthday().isBefore(data.start())) {
            errors.put("birthday", "This must be before their start date.");
        }
        if ("Offboarding".equals(data.status())) {
            if (data.lastDay() == null) errors.put("lastDay", "Choose their last working day.");
            else if (data.lastDay().isBefore(data.start())) errors.put("start", "This is after their last working day.");
        }
        if (!errors.isEmpty()) throw new InvalidRequestException(errors);
        employee.apply(data);
        EmployeeDto saved = employees.saveAndFlush(employee).toDto();
        accounts.findByEmployeeId(saved.id()).ifPresent(account -> account.describe(saved.name(), saved.email()));
        return saved;
    }
}
