package com.employeehrm.controller;

import com.employeehrm.dto.EmployeeDto;
import com.employeehrm.dto.EmployeeList;
import com.employeehrm.dto.EmployeeSearch;
import com.employeehrm.dto.WorkforceSummary;
import com.employeehrm.security.SignedIn;
import com.employeehrm.service.EmployeeService;
import com.employeehrm.service.WorkforceService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/employees")
class EmployeeController {
    private final EmployeeService employees;
    private final WorkforceService workforce;

    EmployeeController(EmployeeService employees, WorkforceService workforce) {
        this.employees = employees;
        this.workforce = workforce;
    }

    @GetMapping
    EmployeeList search(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "") String department,
            @RequestParam(defaultValue = "") String type,
            @RequestParam(defaultValue = "name") String sort,
            @RequestParam(defaultValue = "false") boolean descending,
            @RequestParam(defaultValue = "100") int limit,
            @AuthenticationPrincipal SignedIn signedIn) {
        return employees.search(new EmployeeSearch(q, department, type, sort, descending, limit), signedIn);
    }

    @GetMapping("/{id}")
    EmployeeDto find(@PathVariable Long id, @AuthenticationPrincipal SignedIn signedIn) {
        return employees.find(id, signedIn);
    }

    @GetMapping("/summary")
    WorkforceSummary summary(@AuthenticationPrincipal SignedIn signedIn) {
        return workforce.summary(LocalDate.now(), signedIn);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    EmployeeDto add(@Valid @RequestBody EmployeeDto data, @AuthenticationPrincipal SignedIn signedIn) {
        return employees.add(data, signedIn);
    }

    @PutMapping("/{id}")
    EmployeeDto update(@PathVariable Long id, @Valid @RequestBody EmployeeDto data, @AuthenticationPrincipal SignedIn signedIn) {
        return employees.update(id, data, signedIn);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long id, @AuthenticationPrincipal SignedIn signedIn) {
        employees.delete(id, signedIn);
    }
}
