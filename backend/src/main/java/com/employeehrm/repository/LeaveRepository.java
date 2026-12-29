package com.employeehrm.repository;

import com.employeehrm.dto.LeaveView;
import com.employeehrm.model.LeaveRequest;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface LeaveRepository extends JpaRepository<LeaveRequest, Long> {
    /** Everyone's when `employeeId` is null and `country` is empty. */
    @Query("""
            select new com.employeehrm.dto.LeaveView(r, e.name, e.department, e.country, case when a.id is null then false else true end) from LeaveRequest r join Employee e on e.id = r.employeeId left join Account a on a.employeeId = e.id and a.role = 'HR'
            where (:employeeId is null or r.employeeId = :employeeId) and (:country = '' or e.country = :country) order by r.id""")
    List<LeaveView> findViews(Long employeeId, String country);

    @Query("select new com.employeehrm.dto.LeaveView(r, e.name, e.department, e.country, case when a.id is null then false else true end) from LeaveRequest r join Employee e on e.id = r.employeeId left join Account a on a.employeeId = e.id and a.role = 'HR' where r.id = :id")
    LeaveView findView(Long id);

    List<LeaveRequest> findByEmployeeIdAndStatusNot(Long employeeId, String status);
}
