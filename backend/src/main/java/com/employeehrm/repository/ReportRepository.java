package com.employeehrm.repository;

import java.time.LocalDate;
import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Repository;

/** Hands rows over one by one, so a report on everyone needs no more memory than one on a few. An empty country or department means all. */
@Repository
public class ReportRepository {
    private static final String EVERYONE = "select * from employees where (? = '' or country = ?) and (? = '' or department = ?) order by id";
    private static final String MOVEMENT = """
            select id, name, department, title, change, moved_on from (
              select id, name, department, country, title, 'Joiner' change, start_date moved_on from employees
              union all select id, name, department, country, title, 'Leaver', last_day from employees where last_day is not null) moves
            where (? = '' or country = ?) and (? = '' or department = ?) and moved_on between ? and ? order by moved_on desc, id""";

    private final JdbcTemplate jdbc;

    ReportRepository(DataSource dataSource) {
        jdbc = new JdbcTemplate(dataSource);
        jdbc.setFetchSize(1000); // PostgreSQL otherwise sends every row before the first is read
    }

    public void eachEmployee(String country, String department, RowCallbackHandler reader) {
        jdbc.query(EVERYONE, reader, country, country, department, department);
    }

    /** Everyone who started or left between two days, newest first. */
    public void eachMovement(String country, String department, LocalDate from, LocalDate to, RowCallbackHandler reader) {
        jdbc.query(MOVEMENT, reader, country, country, department, department, from, to);
    }
}
