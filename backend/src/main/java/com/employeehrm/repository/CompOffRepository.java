package com.employeehrm.repository;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The comp off HR has given each person for each year. Nobody has any until HR sets it. */
@Repository
public class CompOffRepository {
    private final JdbcClient jdbc;

    CompOffRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public int find(Long employeeId, int year) {
        return jdbc.sql("select days from comp_off where employee_id = ? and leave_year = ?").params(employeeId, year).query(Integer.class).optional().orElse(0);
    }

    /** Hold the employee first (findForUpdate), so two changes can't both try to add the row. */
    public void save(Long employeeId, int year, int days) {
        int changed = jdbc.sql("update comp_off set days = ? where employee_id = ? and leave_year = ?").params(days, employeeId, year).update();
        if (changed == 0) jdbc.sql("insert into comp_off (employee_id, leave_year, days) values (?, ?, ?)").params(employeeId, year, days).update();
    }
}
