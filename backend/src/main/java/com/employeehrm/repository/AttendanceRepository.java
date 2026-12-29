package com.employeehrm.repository;

import com.employeehrm.dto.AttendanceDay.Entry;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Check-in and check-out times. An empty country or status means all of them; `text` is a lower-case LIKE pattern with ! as its escape. */
@Repository
public class AttendanceRepository {
    private static final String MATCHING = """
             from attendance a join employees e on e.id = a.employee_id
            where a.work_date = :day and (:country = '' or e.country = :country) and (:text = '' or lower(e.name) like :text escape '!')""";

    private final JdbcClient jdbc;

    AttendanceRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Entry> find(LocalDate day, String country, String text, String status, int limit) {
        return jdbc.sql("select e.id, e.name, e.department, a.work_date, a.check_in, a.check_out, a.status" + MATCHING
                        + " and (:status = '' or a.status = :status) order by e.name, e.id limit :limit")
                .param("day", day).param("country", country).param("text", text).param("status", status).param("limit", limit)
                .query((row, index) -> new Entry(row.getLong(1), row.getString(2), row.getString(3), row.getObject(4, LocalDate.class),
                        row.getObject(5, LocalTime.class), row.getObject(6, LocalTime.class), row.getString(7))).list();
    }

    public Map<String, Long> countByStatus(LocalDate day, String country, String text) {
        Map<String, Long> counts = new HashMap<>();
        jdbc.sql("select a.status, count(*)" + MATCHING + " group by a.status")
                .param("day", day).param("country", country).param("text", text)
                .query(row -> {
                    counts.put(row.getString(1), row.getLong(2));
                });
        return counts;
    }
}
