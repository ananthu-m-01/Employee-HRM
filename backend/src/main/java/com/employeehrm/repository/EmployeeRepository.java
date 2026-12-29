package com.employeehrm.repository;

import com.employeehrm.model.Employee;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    /** Empty filters match everyone. `text` is a lower-case LIKE pattern with ! as its escape. */
    @Query("""
            select e from Employee e
            where (:country = '' or e.country = :country)
              and (:department = '' or e.department = :department) and (:type = '' or e.type = :type)
              and (:text = '' or lower(e.name) like :text escape '!' or lower(e.title) like :text escape '!'
                or lower(e.location) like :text escape '!' or lower(e.lead) like :text escape '!')""")
    Page<Employee> search(String country, String text, String department, String type, Pageable page);

    @Query("select e from Employee e where (:country = '' or e.country = :country) order by e.start desc, e.id desc")
    List<Employee> findNewest(String country, Limit limit);

    @Query("select e from Employee e where (:country = '' or e.country = :country) and e.status = 'Onboarding' and e.start <= :day order by e.start desc, e.id desc")
    List<Employee> findOnboarding(String country, LocalDate day, Limit limit);

    interface CountryCount {
        String getCountry();

        long getTotal();
    }

    @Query("select e.country as country, count(e) as total from Employee e group by e.country")
    List<CountryCount> countByCountry();

    Optional<Employee> findByEmail(String email);

    boolean existsByIdAndLastDayBefore(Long id, LocalDate date);

    /** Holds the row, so two leave requests for one person are checked one after the other. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Employee e where e.id = :id")
    Optional<Employee> findForUpdate(Long id);
}
