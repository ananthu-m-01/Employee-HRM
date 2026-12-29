package com.employeehrm.repository;

import com.employeehrm.model.Holiday;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HolidayRepository extends JpaRepository<Holiday, Long> {
    List<Holiday> findAllByOrderById();

    boolean existsByNameIgnoreCaseAndDateAndCountryAndIdNot(String name, LocalDate date, String country, Long id);
}
