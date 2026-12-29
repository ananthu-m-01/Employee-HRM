package com.employeehrm.config;

import javax.sql.DataSource;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

/** Fills a new, empty database with the sample company. Never touches one that has data. */
@Component
@ConditionalOnProperty("hrm.sample-data")
class SampleData implements ApplicationRunner {
    private final JdbcTemplate jdbc;
    private final DataSource dataSource;

    SampleData(JdbcTemplate jdbc, DataSource dataSource) {
        this.jdbc = jdbc;
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        Integer rows = jdbc.queryForObject("select (select count(*) from employees) + (select count(*) from holidays)", Integer.class);
        if (rows != null && rows == 0) {
            var script = new ResourceDatabasePopulator(false, false, "UTF-8", new ClassPathResource("sample-data.sql"), new ClassPathResource("public-holidays.sql"),
                    new ClassPathResource("sample-attendance.sql"));
            script.execute(dataSource);
        }
    }
}
