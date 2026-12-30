package com.employeehrm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.employeehrm.service.AbsenceService;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** Aisha works in Dubai, four hours ahead of UTC, and gets her login on Wednesday 3 February 2027. */
class AbsenceTest extends ApiTestBase {
    @MockitoBean
    Clock clock;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    EntityManager entities;

    @Autowired
    AbsenceService absences;

    @BeforeEach
    void giveAishaALogin() throws Exception {
        createLogin(AISHA, "EMPLOYEE");
        entities.flush();
        jdbc.update("update accounts set created_at = timestamp with time zone '2027-02-03 08:00:00+00' where employee_id = ?", AISHA);
    }

    private void updateAt(String instant) {
        entities.flush();
        when(clock.instant()).thenReturn(Instant.parse(instant));
        absences.update();
    }

    private List<String> absent() {
        return jdbc.queryForList("select cast(work_date as varchar) from attendance where employee_id = ? and work_date > date '2027-01-01' and status = 'Absent' order by work_date", String.class, AISHA);
    }

    @Test
    void waitsForTheDayToEndWhereTheyWork() {
        updateAt("2027-02-04T19:59:00Z"); // 23:59 on Thursday in Dubai
        assertThat(absent()).isEmpty();
        updateAt("2027-02-04T20:00:00Z"); // midnight
        assertThat(absent()).containsExactly("2027-02-04");
        updateAt("2027-02-04T21:00:00Z");
        assertThat(absent()).containsExactly("2027-02-04");
    }

    @Test
    void skipsDaysOffAndDaysTheyCameIn() {
        jdbc.update("insert into holidays (name, holiday_date, yearly, country) values ('Test day', date '2027-02-08', false, 'UAE'), ('Elsewhere', date '2027-02-09', false, 'India')");
        jdbc.update("insert into attendance (employee_id, work_date, check_in) values (?, date '2027-02-05', time '09:00')", AISHA);
        jdbc.update("insert into leave_requests (employee_id, kind, from_date, to_date, status) values (?, 'Sick leave', date '2027-02-10', date '2027-02-10', 'approved'), (?, 'Sick leave', date '2027-02-11', date '2027-02-11', 'pending')", AISHA, AISHA);
        updateAt("2027-02-12T06:00:00Z");
        // Not the 5th (came in), 6th and 7th (weekend), 8th (holiday) or 10th (leave). Leave nobody has approved doesn't count.
        assertThat(absent()).containsExactly("2027-02-04", "2027-02-09", "2027-02-11");

        jdbc.update("update leave_requests set status = 'approved' where employee_id = ?", AISHA);
        updateAt("2027-02-12T07:00:00Z");
        assertThat(absent()).containsExactly("2027-02-04", "2027-02-09");
    }

    @Test
    void forgettingToCheckOutIsAHalfDay() {
        jdbc.update("insert into attendance (employee_id, work_date, check_in, worked_seconds) values (?, date '2027-02-04', time '09:00', 3600), (?, date '2027-02-05', time '09:00', 21600)", AISHA, AISHA);
        String halfDays = "select count(*) from attendance where half_day and employee_id = " + AISHA;
        updateAt("2027-02-04T19:59:00Z");
        assertThat(jdbc.queryForObject(halfDays, Integer.class)).isZero();
        updateAt("2027-02-06T06:00:00Z");
        assertThat(jdbc.queryForObject(halfDays, Integer.class)).isEqualTo(1);
    }

    @Test
    void leavesOutEveryoneWhoCannotCheckIn() throws Exception {
        jdbc.update("update employees set last_day = date '2027-02-04' where id = ?", AISHA);
        updateAt("2027-02-12T06:00:00Z");
        assertThat(absent()).containsExactly("2027-02-04");
        assertThat(jdbc.queryForObject("select count(*) from attendance where work_date > date '2027-01-01'", Integer.class)).isEqualTo(1);
        send(get("/api/attendance?date=2027-02-04")).andExpect(jsonPath("$.absent").value(1)).andExpect(jsonPath("$.items[0].name").value("Aisha Khan"));
    }
}
