package com.employeehrm.repository;

import com.employeehrm.model.Holiday;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HolidayRepository extends JpaRepository<Holiday, Long> {
    List<Holiday> findAllByOrderById();

    List<Holiday> findByCountryInOrderById(List<String> countries);

    /** The holidays someone in this country gets: their own and those for everywhere. */
    default List<Holiday> findFor(String country) {
        return findByCountryInOrderById(country == null ? List.of("") : List.of("", country));
    }

    boolean existsByNameIgnoreCaseAndDateAndCountryAndIdNot(String name, LocalDate date, String country, Long id);
}
