package com.employeehrm;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

class CheckInTest extends ApiTestBase {
    @MockitoBean
    Clock clock;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    EntityManager entities;

    /** Saves, then clears, what the test's transaction remembers, so the change is seen. */
    private void setAisha(String column, Object value) {
        entities.flush();
        jdbc.update("update employees set " + column + " = ? where id = ?", value, AISHA);
        entities.clear();
    }

    private void at(String instant) {
        when(clock.instant()).thenReturn(Instant.parse(instant));
    }

    /** Aisha works in Dubai, four hours ahead of UTC. */
    private void becomeAisha() throws Exception {
        String temporary = createLogin(AISHA, "EMPLOYEE");
        session = signIn("aisha.khan@example.com", temporary);
        choosePassword(temporary);
    }

    private ResultActions press(String button) throws Exception {
        return send(post("/api/attendance/" + button));
    }

    @Test
    void addsUpEveryStretchOfTheDay() throws Exception {
        var hr = session;
        becomeAisha();
        at("2027-02-01T05:20:59Z");
        send(get("/api/attendance/today")).andExpect(status().isOk()).andExpect(jsonPath("$.date").value("2027-02-01")).andExpect(jsonPath("$.working").value(false))
                .andExpect(jsonPath("$.workedSeconds").value(0)).andExpect(jsonPath("$.fullDaySeconds").value(21600)).andExpect(jsonPath("$.times", hasSize(0)));
        rejected(press("check-out"), "checkOut", "aren’t checked in");
        press("check-in").andExpect(status().isOk()).andExpect(jsonPath("$.working").value(true)).andExpect(jsonPath("$.status").value("On time")).andExpect(jsonPath("$.halfDay").value(false));
        rejected(press("check-out"), "checkOut", "only just");
        rejected(press("check-in"), "checkIn", "already");
        at("2027-02-01T05:21:29Z");
        send(get("/api/attendance/today")).andExpect(jsonPath("$.workedSeconds").value(30));

        at("2027-02-01T08:20:59Z"); // three hours
        press("check-out").andExpect(jsonPath("$.working").value(false)).andExpect(jsonPath("$.workedSeconds").value(10800)).andExpect(jsonPath("$.halfDay").value(true));
        at("2027-02-01T09:00:00Z");
        press("check-in").andExpect(jsonPath("$.workedSeconds").value(10800)).andExpect(jsonPath("$.halfDay").value(false)).andExpect(jsonPath("$.status").value("On time"));
        at("2027-02-01T11:59:59Z"); // a second short of six
        press("check-out").andExpect(jsonPath("$.workedSeconds").value(21599)).andExpect(jsonPath("$.halfDay").value(true));

        var employee = session;
        session = hr;
        send(get("/api/attendance?date=2027-02-01&status=Half day")).andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.halfDay").value(1)).andExpect(jsonPath("$.onTime").value(1))
                .andExpect(jsonPath("$.items[0].halfDay").value(true)).andExpect(jsonPath("$.items[0].checkOut").value("15:59"));
        session = employee;
        at("2027-02-01T12:30:00Z");
        press("check-in");
        at("2027-02-01T12:30:01Z");
        press("check-out").andExpect(jsonPath("$.workedSeconds").value(21600)).andExpect(jsonPath("$.halfDay").value(false)).andExpect(jsonPath("$.times", hasSize(3)))
                .andExpect(jsonPath("$.times[0].in").value("09:20")).andExpect(jsonPath("$.times[0].out").value("12:20"));
        session = hr;
        send(get("/api/attendance?date=2027-02-01")).andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.halfDay").value(0)).andExpect(jsonPath("$.items[0].name").value("Aisha Khan"))
                .andExpect(jsonPath("$.items[0].checkIn").value("09:20")).andExpect(jsonPath("$.items[0].checkOut").value("16:30")).andExpect(jsonPath("$.items[0].workedSeconds").value(21600));
    }

    /** Checked in before each time was kept, so there is only the day itself. */
    @Test
    void carriesOnADayBegunBefore() throws Exception {
        becomeAisha();
        jdbc.update("insert into attendance (employee_id, work_date, check_in) values (?, date '2027-02-01', time '09:00')", AISHA);
        at("2027-02-01T07:00:00Z");
        press("check-out").andExpect(jsonPath("$.workedSeconds").value(7200)).andExpect(jsonPath("$.times[0].out").value("11:00"));
        jdbc.update("insert into attendance (employee_id, work_date, check_in, check_out) values (?, date '2027-02-02', time '09:00', time '10:00')", AISHA);
        at("2027-02-02T07:00:00Z");
        press("check-in").andExpect(jsonPath("$.workedSeconds").value(3600));
        at("2027-02-02T07:00:10Z");
        press("check-out").andExpect(jsonPath("$.workedSeconds").value(3610));
    }

    @Test
    void afterTwentyPastNineIsLate() throws Exception {
        becomeAisha();
        at("2027-02-01T05:21:00Z");
        press("check-in").andExpect(jsonPath("$.times[0].in").value("09:21")).andExpect(jsonPath("$.status").value("Late"));
        at("2027-02-01T20:30:00Z"); // already the next day in Dubai
        send(get("/api/attendance/today")).andExpect(jsonPath("$.date").value("2027-02-02")).andExpect(jsonPath("$.times", hasSize(0)));
    }

    @Test
    void oneCountryCanHaveSeveralTimes() throws Exception {
        becomeAisha();
        at("2027-02-01T17:00:00Z");
        for (String[] expected : new String[][] {{"Seattle, USA", "09:00"}, {"Austin, USA", "11:00"}, {"New York, USA", "12:00"}, {"Pune, India", "22:30"}}) {
            jdbc.update("delete from attendance_times where employee_id = ?", AISHA);
            jdbc.update("delete from attendance where employee_id = ? and work_date = date '2027-02-01'", AISHA);
            setAisha("location", expected[0]);
            press("check-in").andExpect(jsonPath("$.times[0].in").value(expected[1]));
        }
    }

    @Test
    void someoneMarkedAbsentCanStillTurnUp() throws Exception {
        becomeAisha();
        jdbc.update("insert into attendance (employee_id, work_date) values (?, date '2027-02-01')", AISHA);
        at("2027-02-01T07:00:00Z");
        press("check-in").andExpect(jsonPath("$.status").value("Late"));
        setAisha("start_date", LocalDate.parse("2027-03-01"));
        at("2027-02-03T05:00:00Z");
        rejected(press("check-in"), "checkIn", "first day");
    }

    @Test
    void aLoginWithoutAnEmployeeCannotCheckIn() throws Exception {
        rejected(press("check-in"), "employee", "isn’t linked");
    }
}
