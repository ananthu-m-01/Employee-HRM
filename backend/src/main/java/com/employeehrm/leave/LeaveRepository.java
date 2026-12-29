package com.employeehrm.leave;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface LeaveRepository extends JpaRepository<LeaveRequest, Long> {
    List<LeaveRequest> findAllByOrderById();

    List<LeaveRequest> findByEmployeeIdOrderById(Long employeeId);

    List<LeaveRequest> findByEmployeeIdAndStatusNot(Long employeeId, String status);
}
