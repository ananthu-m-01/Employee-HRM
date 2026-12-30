package com.employeehrm.repository;

import com.employeehrm.service.ask.QuestionQuery;
import java.sql.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Runs the queries questions turn into. PostgreSQL refuses any change in these transactions. */
@Repository
@Transactional(readOnly = true)
public class QuestionRepository {
    private final JdbcClient jdbc;

    QuestionRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> rows(QuestionQuery query) {
        return jdbc.sql(query.sql()).params(query.values()).query((result, index) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            for (int column = 1; column <= result.getMetaData().getColumnCount(); column++) {
                Object value = result.getObject(column);
                row.put(result.getMetaData().getColumnLabel(column).toLowerCase(java.util.Locale.ROOT), value instanceof Date day ? day.toLocalDate() : value);
            }
            return row;
        }).list();
    }

    public long count(QuestionQuery query) {
        return jdbc.sql(query.countSql()).params(query.values()).query(Long.class).single();
    }

    /** The countries or departments people are in: `column` is country or department. */
    public List<String> names(String column) {
        return jdbc.sql("select distinct " + column + " from employees order by " + column).query(String.class).list();
    }
}
