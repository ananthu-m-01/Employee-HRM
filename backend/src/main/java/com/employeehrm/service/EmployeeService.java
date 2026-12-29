package com.employeehrm.service;

import com.employeehrm.dto.EmployeeDto;
import com.employeehrm.dto.EmployeeList;
import com.employeehrm.dto.EmployeeSearch;
import com.employeehrm.exception.InvalidRequestException;
import com.employeehrm.exception.NotFoundException;
import com.employeehrm.model.Employee;
import com.employeehrm.repository.AccountRepository;
import com.employeehrm.repository.EmployeeRepository;
import com.employeehrm.security.Roles;
import com.employeehrm.security.SignedIn;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class EmployeeService {
    private static final Set<String> SORTS = Set.of("name", "department", "location", "lead", "type", "start", "status");

    private final EmployeeRepository employees;
    private final AccountRepository accounts;

    EmployeeService(EmployeeRepository employees, AccountRepository accounts) {
        this.employees = employees;
        this.accounts = accounts;
    }

    /** Never more than 1,000 at a time. Employees get a list with only themselves in it. */
    @Transactional(readOnly = true)
    public EmployeeList search(EmployeeSearch search, SignedIn signedIn) {
        if (!signedIn.isHr()) return new EmployeeList(List.of(find(signedIn.employeeId(), signedIn)), 1);
        if (!SORTS.contains(search.sort())) throw new InvalidRequestException("sort", "That column can’t be sorted.");
        String text = search.text().isBlank() ? "" : "%" + search.text().trim().toLowerCase(Locale.ROOT).replaceAll("[!%_]", "!$0") + "%";
        var order = Sort.by(search.descending() ? Sort.Direction.DESC : Sort.Direction.ASC, search.sort(), "id");
        var page = employees.search(signedIn.countryFilter(), text, search.department(), search.type(), PageRequest.of(0, Math.clamp(search.limit(), 1, 1000), order));
        return new EmployeeList(page.map(Employee::toDto).toList(), page.getTotalElements());
    }

    @Transactional(readOnly = true)
    public EmployeeDto find(Long id, SignedIn signedIn) {
        return reached(employees.findById(id), signedIn).toDto();
    }

    public EmployeeDto add(EmployeeDto data, SignedIn signedIn) {
        return save(new Employee(), data, signedIn);
    }

    public EmployeeDto update(Long id, EmployeeDto data, SignedIn signedIn) {
        Employee employee = reached(employees.findForUpdate(id), signedIn);
        refuseHr(id, signedIn);
        return save(employee, data, signedIn);
    }

    /** Also removes their leave requests and login. */
    public void delete(Long id, SignedIn signedIn) {
        if (id.equals(signedIn.employeeId())) throw new InvalidRequestException("id", "You can’t remove yourself.");
        Employee employee = reached(employees.findById(id), signedIn);
        refuseHr(id, signedIn);
        employees.delete(employee);
    }

    /** Someone outside their reach looks the same as someone who doesn't exist. */
    private static Employee reached(Optional<Employee> employee, SignedIn signedIn) {
        return employee.filter(signedIn::mayActFor).orElseThrow(() -> new NotFoundException("This employee"));
    }

    /** HR for one country can't change the record behind a login that reaches more than theirs. */
    private void refuseHr(Long id, SignedIn signedIn) {
        if (signedIn.isLimited() && accounts.findByEmployeeId(id).filter(account -> Roles.HR.equals(account.getRole())).isPresent()) {
            throw new InvalidRequestException("id", "This person has HR access, so only HR for all countries can change their record.");
        }
    }

    private EmployeeDto save(Employee employee, EmployeeDto data, SignedIn signedIn) {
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
        employees.saveAndFlush(employee);
        // Checked once the database has worked out the country. Refusing undoes the save.
        if (!signedIn.mayActFor(employee)) throw new InvalidRequestException("location", "This must be in " + signedIn.country() + ", written like “City, " + signedIn.country() + "”.");
        EmployeeDto saved = employee.toDto();
        accounts.findByEmployeeId(saved.id()).ifPresent(account -> account.describe(saved.name(), saved.email()));
        return saved;
    }
}
