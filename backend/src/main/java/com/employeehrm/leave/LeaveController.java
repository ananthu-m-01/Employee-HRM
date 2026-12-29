package com.employeehrm.leave;

import com.employeehrm.common.InvalidRequestException;
import com.employeehrm.common.NotFoundException;
import com.employeehrm.employee.Employee;
import com.employeehrm.employee.EmployeeRepository;
import com.employeehrm.holiday.HolidayRepository;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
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
@RequestMapping("/api/leave-requests")
@Transactional
class LeaveController {
    private final LeaveRepository requests;
    private final EmployeeRepository employees;
    private final HolidayRepository holidays;

    LeaveController(LeaveRepository requests, EmployeeRepository employees, HolidayRepository holidays) {
        this.requests = requests;
        this.employees = employees;
        this.holidays = holidays;
    }

    @GetMapping
    @Transactional(readOnly = true)
    List<LeaveDto> all() {
        return requests.findAllByOrderById().stream().map(LeaveRequest::toDto).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    LeaveDto add(@Valid @RequestBody LeaveDto data) {
        LeaveRequest request = new LeaveRequest(data);
        check(request);
        return requests.saveAndFlush(request).toDto();
    }

    @PutMapping("/{id}/status")
    LeaveDto decide(@PathVariable Long id, @Valid @RequestBody LeaveDto.Decision decision) {
        LeaveRequest request = find(id);
        // A declined request gave its days back, so they may have been used since.
        if (LeaveRequest.DECLINED.equals(request.status) && !LeaveRequest.DECLINED.equals(decision.status())) check(request);
        request.status = decision.status();
        return requests.saveAndFlush(request).toDto();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long id) {
        requests.delete(find(id));
    }

    private LeaveRequest find(Long id) {
        return requests.findById(id).orElseThrow(() -> new NotFoundException("This leave request"));
    }

    private void check(LeaveRequest request) {
        Employee employee = employees.findForUpdate(request.employeeId)
                .orElseThrow(() -> new InvalidRequestException("employeeId", "Choose who the leave is for."));
        List<LeaveRequest> others = requests.findByEmployeeIdAndStatusNot(request.employeeId, LeaveRequest.DECLINED).stream()
                .filter(other -> !other.id.equals(request.id))
                .toList();
        LeaveRules.check(request, employee, others, holidays.findAll());
    }
}
