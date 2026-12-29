package com.employeehrm.repository;

import com.employeehrm.model.HrLead;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HrTeamRepository extends JpaRepository<HrLead, Long> {}
