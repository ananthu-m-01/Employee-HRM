package com.employeehrm.repository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Absences of the people who can check in: those with an employee login. */
@Repository
public class AbsenceRepository {
    private static final String CHECKING_IN = " from accounts a join employees e on e.id = a.employee_id and a.role = 'EMPLOYEE'";

    private final JdbcClient jdbc;

    AbsenceRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public record Place(String location, String country) {}

    public List<Place> findPlaces() {
        return jdbc.sql("select distinct e.location, e.country" + CHECKING_IN + " order by e.location")
                .query((row, index) -> new Place(row.getString(1), row.getString(2))).list();
    }

    /** Adds an absence for each working day without a check-in. `days` gives when each one began there; only dates and times go into the text. */
    public int add(String location, Map<LocalDate, Instant> days) {
        String values = days.entrySet().stream()
                .map(day -> "(date '" + day.getKey() + "', timestamp with time zone '" + day.getValue().toString().replace('T', ' ').replace("Z", "+00") + "')")
                .collect(Collectors.joining(", "));
        return jdbc.sql("insert into attendance (employee_id, work_date) select e.id, d.work_date" + CHECKING_IN + " cross join (values " + values + """
                        ) d (work_date, began)
                        where e.location = :location and a.created_at < d.began
                          and e.start_date <= d.work_date and (e.last_day is null or e.last_day >= d.work_date)
                          and not exists (select 1 from attendance x where x.employee_id = e.id and x.work_date = d.work_date)
                          and not exists (select 1 from leave_requests r where r.employee_id = e.id and r.status = 'approved' and d.work_date between r.from_date and r.to_date)
                        on conflict do nothing""")
                .param("location", location).update();
    }

    /** Someone who never checked out only has the time up to their last check-out. */
    public int endDays(String location, LocalDate from, LocalDate to, long fullDaySeconds) {
        return jdbc.sql("update attendance set half_day = true where check_in is not null and check_out is null and not half_day and coalesce(worked_seconds, 0) < :fullDay"
                        + " and work_date between :from and :to and employee_id in (select e.id" + CHECKING_IN + " where e.location = :location)")
                .param("fullDay", fullDaySeconds).param("from", from).param("to", to).param("location", location).update();
    }

    /** Takes back absences on days off, for leave approved or holidays added afterwards. */
    public int remove(String location, LocalDate from, LocalDate to, Collection<LocalDate> daysOff) {
        return jdbc.sql("delete from attendance where check_in is null and work_date between :from and :to and employee_id in (select e.id" + CHECKING_IN + """
                         where e.location = :location)
                        and (work_date in (:daysOff) or exists (select 1 from leave_requests r
                          where r.employee_id = attendance.employee_id and r.status = 'approved' and attendance.work_date between r.from_date and r.to_date))""")
                .param("from", from).param("to", to).param("location", location).param("daysOff", daysOff).update();
    }
}
