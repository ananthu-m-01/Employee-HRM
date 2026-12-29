package com.employeehrm.repository;

import com.employeehrm.model.LeaveType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeaveTypeRepository extends JpaRepository<LeaveType, Integer> {
    List<LeaveType> findAllByOrderById();

    Optional<LeaveType> findByName(String name);
}
