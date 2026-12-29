package com.employeehrm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

class AttendanceTest extends ApiTestBase {
    @Autowired
    JdbcTemplate jdbc;

    private ResultActions day(String query) throws Exception {
        return send(get("/api/attendance?date=" + query)).andExpect(status().isOk());
    }

    /** Friday 1 May 2026 has no made-up attendance. */
    private void checkIn(int employee, String in, String out) {
        jdbc.update("insert into attendance (employee_id, work_date, check_in, check_out) values (?, date '2026-05-01', cast(? as time), cast(? as time))", employee, in, out);
    }

    @Test
    void moreThanTwentyMinutesLateIsLate() throws Exception {
        checkIn(4, "09:20", "18:00");
        checkIn(7, "09:21", "18:00");
        checkIn(9, null, null);
        checkIn(13, "08:45", null);
        for (var expected : new Object[][] {{4, "On time"}, {7, "Late"}, {9, "Absent"}, {13, "On time"}}) {
            day("2026-05-01").andExpect(jsonPath("$.items[?(@.employeeId == " + expected[0] + ")].status").value(expected[1]));
        }
        day("2026-05-01").andExpect(jsonPath("$.onTime").value(2)).andExpect(jsonPath("$.late").value(1)).andExpect(jsonPath("$.absent").value(1))
                .andExpect(jsonPath("$.items[?(@.employeeId == 7)].checkIn").value("09:21")).andExpect(jsonPath("$.items[?(@.employeeId == 7)].checkOut").value("18:00"));
        day("2026-05-01&status=Late").andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.items", hasSize(1))).andExpect(jsonPath("$.onTime").value(2));
        day("2026-05-01&q=ravi").andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.items[0].name").value("Ravi Menon"));
        send(get("/api/attendance?date=2026-05-01&status=Early")).andExpect(status().isBadRequest());
    }

    /** Weekends, holidays and days outside 1 to 29 December have nothing. */
    @Test
    void onlyWorkingDaysInDecemberAreFilled() throws Exception {
        for (String empty : new String[] {"2026-11-30", "2026-12-05", "2026-12-25", "2026-12-30"}) day(empty).andExpect(jsonPath("$.total").value(0)).andExpect(jsonPath("$.items", hasSize(0)));
        for (String filled : new String[] {"2026-12-01", "2026-12-29"}) {
            String body = day(filled).andReturn().getResponse().getContentAsString();
            assertThat(JsonPath.<Integer>read(body, "$.total")).isGreaterThan(30);
        }
        day("2026-12-02&q=Aisha Khan").andExpect(jsonPath("$.total").value(0)); // National Day in the UAE
        day("2026-12-29&q=Hannah Weiss").andExpect(jsonPath("$.total").value(0)); // on approved leave
        assertThat(jdbc.queryForObject("select count(*) from attendance where check_in is not null and (check_out < time '18:00' or check_in < time '08:40')", Integer.class)).isZero();
    }

    @Test
    void isForHrOnly() throws Exception {
        String temporary = createLogin(AISHA, "EMPLOYEE");
        session = signIn("aisha.khan@example.com", temporary);
        choosePassword(temporary);
        send(get("/api/attendance?date=2026-12-01")).andExpect(status().isForbidden());
    }
}
