package com.employeehrm.repository;

import com.employeehrm.dto.AttendanceDay.Entry;
import java.sql.Types;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Check-in and check-out times. An empty country or status means all of them; `text` is a lower-case LIKE pattern with ! as its escape. */
@Repository
public class AttendanceRepository {
    public static final String HALF_DAY = "Half day";
    private static final String MATCHING = """
             from attendance a join employees e on e.id = a.employee_id
            where a.work_date = :day and (:country = '' or e.country = :country) and (:text = '' or lower(e.name) like :text escape '!')""";

    private final JdbcClient jdbc;

    AttendanceRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Entry> find(LocalDate day, String country, String text, String status, int limit) {
        return jdbc.sql("select e.id, e.name, e.department, a.work_date, a.check_in, a.check_out, a.status, a.worked_seconds, a.half_day" + MATCHING
                        + " and (:status = '' or a.status = :status or (:status = '" + HALF_DAY + "' and a.half_day)) order by e.name, e.id limit :limit")
                .param("day", day).param("country", country).param("text", text).param("status", status).param("limit", limit)
                .query((row, index) -> new Entry(row.getLong(1), row.getString(2), row.getString(3), row.getObject(4, LocalDate.class),
                        row.getObject(5, LocalTime.class), row.getObject(6, LocalTime.class), row.getString(7),
                        worked(row.getObject(8, Integer.class), row.getObject(5, LocalTime.class), row.getObject(6, LocalTime.class)), row.getBoolean(9))).list();
    }

    /** One person's day. `checkOut` is empty while they are checked in. */
    public record Day(LocalTime checkIn, LocalTime checkOut, String status, long workedSeconds, boolean halfDay) {}

    /** One stretch of work. */
    public record Stretch(Instant in, Instant out) {}

    public Optional<Day> findDay(long employeeId, LocalDate day) {
        return jdbc.sql("select check_in, check_out, status, worked_seconds, half_day from attendance where work_date = :day and employee_id = :id")
                .param("day", day).param("id", employeeId)
                .query((row, index) -> {
                    LocalTime in = row.getObject(1, LocalTime.class);
                    LocalTime out = row.getObject(2, LocalTime.class);
                    Long worked = worked(row.getObject(4, Integer.class), in, out);
                    return new Day(in, out, row.getString(3), worked == null ? 0 : worked, row.getBoolean(5));
                }).optional();
    }

    public List<Stretch> findStretches(long employeeId, LocalDate day) {
        return jdbc.sql("select checked_in, checked_out from attendance_times where work_date = :day and employee_id = :id order by checked_in, id")
                .param("day", day).param("id", employeeId)
                .query((row, index) -> new Stretch(instant(row.getObject(1, OffsetDateTime.class)), instant(row.getObject(2, OffsetDateTime.class)))).list();
    }

    public void addStretch(long employeeId, LocalDate day, Instant in) {
        jdbc.sql("insert into attendance_times (employee_id, work_date, checked_in) values (:id, :day, :in)")
                .param("id", employeeId).param("day", day).param("in", in.atOffset(ZoneOffset.UTC)).update();
    }

    public void endStretch(long employeeId, LocalDate day, Instant out) {
        jdbc.sql("update attendance_times set checked_out = :out where work_date = :day and employee_id = :id and checked_out is null")
                .param("id", employeeId).param("day", day).param("out", out.atOffset(ZoneOffset.UTC)).update();
    }

    /** The first check-in of the day. Someone marked absent who turns up after all already has a row. */
    public void start(long employeeId, LocalDate day, LocalTime time) {
        int found = jdbc.sql("update attendance set check_in = :time, worked_seconds = 0 where work_date = :day and employee_id = :id")
                .param("time", time).param("day", day).param("id", employeeId).update();
        if (found == 0) {
            jdbc.sql("insert into attendance (employee_id, work_date, check_in, worked_seconds) values (:id, :day, :time, 0)")
                    .param("id", employeeId).param("day", day).param("time", time).update();
        }
    }

    /** `checkOut` is null when they have come back. */
    public void save(long employeeId, LocalDate day, LocalTime checkOut, long workedSeconds, boolean halfDay) {
        jdbc.sql("update attendance set check_out = cast(:out as time), worked_seconds = :worked, half_day = :half where work_date = :day and employee_id = :id")
                .param("out", checkOut, Types.TIME).param("worked", workedSeconds).param("half", halfDay).param("day", day).param("id", employeeId).update();
    }

    private static Long worked(Integer saved, LocalTime in, LocalTime out) {
        if (saved != null) return saved.longValue();
        return in == null || out == null ? null : Duration.between(in, out).toSeconds();
    }

    private static Instant instant(OffsetDateTime time) {
        return time == null ? null : time.toInstant();
    }

    /** Half days are counted on their own, and again as on time or late. */
    public Map<String, Long> countByStatus(LocalDate day, String country, String text) {
        Map<String, Long> counts = new HashMap<>();
        jdbc.sql("select a.status, count(*), count(case when a.half_day then 1 end)" + MATCHING + " group by a.status")
                .param("day", day).param("country", country).param("text", text)
                .query(row -> {
                    counts.put(row.getString(1), row.getLong(2));
                    counts.merge(HALF_DAY, row.getLong(3), Long::sum);
                });
        return counts;
    }
}
