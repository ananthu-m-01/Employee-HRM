package com.employeehrm.service;

import com.employeehrm.dto.LeaveDto;
import com.employeehrm.dto.LeaveView;
import com.employeehrm.exception.InvalidRequestException;
import com.employeehrm.exception.NotFoundException;
import com.employeehrm.model.Employee;
import com.employeehrm.model.LeaveRequest;
import com.employeehrm.model.LeaveType;
import com.employeehrm.repository.CompOffRepository;
import com.employeehrm.repository.EmployeeRepository;
import com.employeehrm.repository.HolidayRepository;
import com.employeehrm.repository.LeaveRepository;
import com.employeehrm.repository.LeaveTypeRepository;
import com.employeehrm.security.SignedIn;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class LeaveService {
    private final LeaveRepository requests;
    private final EmployeeRepository employees;
    private final HolidayRepository holidays;
    private final LeaveTypeRepository types;
    private final CompOffRepository compOff;
    private final HrGuard guard;

    LeaveService(LeaveRepository requests, EmployeeRepository employees, HolidayRepository holidays, LeaveTypeRepository types, CompOffRepository compOff, HrGuard guard) {
        this.requests = requests;
        this.employees = employees;
        this.holidays = holidays;
        this.types = types;
        this.compOff = compOff;
        this.guard = guard;
    }

    /** Employees only get their own, and HR only the people they reach. */
    @Transactional(readOnly = true)
    public List<LeaveView> all(SignedIn signedIn) {
        return signedIn.isHr() ? requests.findViews(null, signedIn.countryFilter()) : requests.findViews(signedIn.employeeId(), "");
    }

    public LeaveView add(LeaveDto data, SignedIn signedIn) {
        if (!signedIn.isHr() && !data.employeeId().equals(signedIn.employeeId())) throw new InvalidRequestException("employeeId", "You can only request your own leave.");
        if (!LeaveType.UNPAID.equals(data.kind()) && types.findByName(data.kind()).isEmpty()) throw new InvalidRequestException("kind", "Choose a type from the list.");
        LeaveRequest request = new LeaveRequest(data);
        check(request, signedIn);
        return requests.findView(requests.saveAndFlush(request).getId());
    }

    public LeaveView decide(Long id, LeaveDto.Decision decision, SignedIn signedIn) {
        LeaveRequest request = find(id, signedIn);
        if (isOwn(request, signedIn)) throw new InvalidRequestException("status", "You can’t decide on your own leave.");
        guard.check(request.getEmployeeId(), signedIn, "status", "leave");
        // A declined request gave its days back, so they may have been used since.
        if (LeaveRequest.DECLINED.equals(request.getStatus()) && !LeaveRequest.DECLINED.equals(decision.status())) check(request, signedIn);
        request.setStatus(decision.status());
        return requests.findView(requests.saveAndFlush(request).getId());
    }

    /** People can take back their own request until HR has decided. That includes people in HR. */
    public void delete(Long id, SignedIn signedIn) {
        LeaveRequest request = find(id, signedIn);
        if (!isOwn(request, signedIn)) guard.check(request.getEmployeeId(), signedIn, "status", "leave");
        else if (!LeaveRequest.PENDING.equals(request.getStatus())) throw new InvalidRequestException("status", "HR has already decided on this request. Ask them to change it.");
        requests.delete(request);
    }

    private static boolean isOwn(LeaveRequest request, SignedIn signedIn) {
        return request.getEmployeeId().equals(signedIn.employeeId());
    }

    /** Someone else's request looks the same as one that doesn't exist. */
    private LeaveRequest find(Long id, SignedIn signedIn) {
        return requests.findById(id)
                .filter(request -> employees.findById(request.getEmployeeId()).filter(signedIn::mayActFor).isPresent())
                .orElseThrow(() -> new NotFoundException("This leave request"));
    }

    private void check(LeaveRequest request, SignedIn signedIn) {
        Employee employee = employees.findForUpdate(request.getEmployeeId())
                .filter(signedIn::mayActFor)
                .orElseThrow(() -> new InvalidRequestException("employeeId", "Choose who the leave is for."));
        List<LeaveRequest> others = requests.findByEmployeeIdAndStatusNot(request.getEmployeeId(), LeaveRequest.DECLINED).stream()
                .filter(other -> !other.getId().equals(request.getId()))
                .toList();
        LeaveRules.check(request, types.findByName(request.getKind()).orElse(null), employee, year -> compOff.find(employee.getId(), year), others, holidays.findFor(employee.getCountry()));
    }
}
