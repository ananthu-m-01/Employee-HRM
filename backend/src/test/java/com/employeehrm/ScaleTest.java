package com.employeehrm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

/** What the server works out so the app never needs everyone at once, and what protects it. */
class ScaleTest extends ApiTestBase {
    private static final String PERSON = """
            {"name":"%s","email":"%s@example.com","title":"Analyst","department":"Finance","lead":"Helena","location":"Kochi, India",
             "type":"Permanent","format":"Office","status":"%s","start":"%s","lastDay":%s,"birthday":"%s","salary":4000,"leaveTaken":0}""";

    @Autowired
    JdbcTemplate jdbc;

    private void add(String name, String start, String lastDay, String birthday) throws Exception {
        send(post("/api/employees"), PERSON.formatted(name, name.replace(" ", "."), lastDay == null ? "Active" : "Offboarding", start, lastDay == null ? "null" : "\"" + lastDay + "\"", birthday))
                .andExpect(status().isCreated());
    }

    @Test
    void searchesSortsAndLimits() throws Exception {
        send(get("/api/employees?q=TOMÁS&limit=1")).andExpect(jsonPath("$.items", hasSize(1))).andExpect(jsonPath("$.items[0].name").value("Tomás Silva"));
        send(get("/api/employees").param("q", "%")).andExpect(jsonPath("$.total").value(0));
        send(get("/api/employees").param("q", "_")).andExpect(jsonPath("$.total").value(0));
        send(get("/api/employees?limit=3")).andExpect(jsonPath("$.items", hasSize(3))).andExpect(jsonPath("$.total").value(47));
        send(get("/api/employees?limit=-5")).andExpect(jsonPath("$.items", hasSize(1)));
        send(get("/api/employees?sort=salary")).andExpect(status().isBadRequest());
        send(get("/api/employees?limit=many")).andExpect(status().isBadRequest());
        send(get("/api/employees/999")).andExpect(status().isNotFound());
        String newest = send(get("/api/employees?sort=start&descending=true&department=Finance")).andReturn().getResponse().getContentAsString();
        List<String> starts = JsonPath.read(newest, "$.items[*].start");
        assertThat(starts).isNotEmpty().isSortedAccordingTo(java.util.Comparator.reverseOrder());
        assertThat(JsonPath.<List<String>>read(newest, "$.items[*].department")).containsOnly("Finance");
    }

    @Test
    void countsTheWorkforce() throws Exception {
        LocalDate today = LocalDate.now();
        String before = send(get("/api/employees/summary")).andReturn().getResponse().getContentAsString();
        int headcount = JsonPath.read(before, "$.headcount");
        int joined = JsonPath.read(before, "$.joined[11]");
        add("Joins Today", today.toString(), null, "1990-01-01");
        add("Joins Tomorrow", today.plusDays(1).toString(), null, "1990-01-01");
        add("Leaves Today", "2020-01-01", today.toString(), "1990-01-01");
        add("Left Yesterday", "2020-01-01", today.minusDays(1).toString(), "1990-01-01");
        String after = send(get("/api/employees/summary")).andExpect(jsonPath("$.headcount").value(headcount + 2)).andExpect(jsonPath("$.joined[11]").value(joined + 1))
                .andExpect(jsonPath("$.newest", hasSize(5))).andReturn().getResponse().getContentAsString();
        List<Integer> atEnd = JsonPath.read(after, "$.headcountByMonth");
        List<Integer> joiners = JsonPath.read(after, "$.joined");
        List<Integer> leavers = JsonPath.read(after, "$.resigned");
        assertThat(atEnd).hasSize(12).last().isEqualTo(headcount + 2);
        for (int i = 1; i < 12; i++) assertThat(atEnd.get(i)).isEqualTo(atEnd.get(i - 1) + joiners.get(i) - leavers.get(i));
        assertThat(leavers.stream().mapToInt(Integer::intValue).sum()).isEqualTo(JsonPath.<List<Integer>>read(before, "$.resigned").stream().mapToInt(Integer::intValue).sum() + 1);
    }

    @Test
    void calendarCountsBirthdaysAndAnniversaries() throws Exception {
        add("Leap Year", "2024-02-29", "2027-03-10", "2000-02-29");
        send(get("/api/calendar?from=2027-02-22&to=2027-04-04"))
                .andExpect(jsonPath("$[?(@.day == '2027-02-28' && @.type == 'birthday')].name", hasItem("Leap Year")))
                .andExpect(jsonPath("$[?(@.day == '2027-02-28' && @.type == 'years')].count", hasItem(1)))
                .andExpect(jsonPath("$[?(@.day == '2027-03-10' && @.type == 'end')].count", hasItem(1)));
        send(get("/api/calendar/2027-02-28?types=birthday,years")).andExpect(jsonPath("$", hasSize(2))).andExpect(jsonPath("$[1].start").value("2024-02-29"));
        send(get("/api/calendar/2027-02-28?types=years")).andExpect(jsonPath("$", hasSize(1)));
        send(get("/api/calendar/2028-02-28?types=birthday")).andExpect(jsonPath("$", hasSize(0)));
        send(get("/api/calendar/2028-02-29?types=birthday")).andExpect(jsonPath("$", hasSize(0))); // after their last day
        send(get("/api/calendar/2024-02-29?types=start,years")).andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].type").value("start"));
        send(get("/api/calendar?from=2026-01-01&to=2027-01-01")).andExpect(status().isBadRequest());
    }

    @Test
    void reportsCoverEveryone() throws Exception {
        for (String id : new String[] {"employees", "balances", "movement", "attendance", "pay"}) {
            send(get("/api/reports/" + id + "?limit=5")).andExpect(status().isOk()).andExpect(jsonPath("$.rows", hasSize(5)));
        }
        send(get("/api/reports/employees?limit=5")).andExpect(jsonPath("$.total").value(47)).andExpect(jsonPath("$.figures[0].value").value(47.0));
        send(get("/api/reports/leave")).andExpect(jsonPath("$.total").value(9));
        send(get("/api/reports/leave?from=2030-01-01&to=2030-02-01")).andExpect(jsonPath("$.total").value(0)).andExpect(jsonPath("$.breakdown", hasSize(0)));
        send(get("/api/reports/balances?department=Finance")).andExpect(jsonPath("$.breakdown", hasSize(1)));
        send(get("/api/reports/secrets")).andExpect(status().isNotFound());
        Double paid = JsonPath.read(send(get("/api/reports/pay")).andReturn().getResponse().getContentAsString(), "$.figures[0].value");
        assertThat(paid).isEqualTo(jdbc.queryForObject("select sum(salary) from employees", Double.class));
    }

    @Test
    void filesAreSafeForSpreadsheetsAndNoted() throws Exception {
        send(post("/api/employees"), PERSON.formatted("=HYPERLINK(1)", "formula", "Active", "2020-01-01", "null", "1990-01-01").replace("Analyst", "Analyst, senior")).andExpect(status().isCreated());
        String file = send(get("/api/reports/employees/file")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(file).startsWith("\uFEFFEmployee,Department,Job title").contains("'=HYPERLINK(1),Finance,\"Analyst, senior\"").contains("Tomás Silva");
        assertThat(file.lines().count()).isEqualTo(49);
        assertThat(jdbc.queryForObject("select count(*) from audit_log where path = '/api/reports/employees/file' and account_id is not null", Integer.class)).isEqualTo(1);
        send(delete("/api/employees/4")).andExpect(status().isNoContent());
        assertThat(jdbc.queryForObject("select count(*) from audit_log where method = 'DELETE' and path = '/api/employees/4' and status = 204", Integer.class)).isEqualTo(1);
    }

    @Test
    void hrTeamCountsWhoTheyLookAfter() throws Exception {
        int everyone = jdbc.queryForObject("select count(*) from employees", Integer.class);
        int inIndia = jdbc.queryForObject("select count(*) from employees where location like '%, India'", Integer.class);
        add("Extra Person", "2024-01-01", null, "1990-01-01"); // in Kochi, India
        send(get("/api/hr-team")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(23))
                .andExpect(jsonPath("$[0].title").value("Global Head of HR"))
                .andExpect(jsonPath("$[0].employees").value(everyone + 1))
                .andExpect(jsonPath("$[0].country").doesNotExist())
                .andExpect(jsonPath("$[?(@.country=='India')].employees").value(inIndia + 1))
                .andExpect(jsonPath("$[?(@.country=='India')].reportsTo").value("Eleanor Ashworth"));
    }

    @Test
    void leaveSaysWhoseItIs() throws Exception {
        leave(AISHA, "Sick leave", "2027-02-01", "2027-02-02").andExpect(jsonPath("$.name").value(containsString("Aisha"))).andExpect(jsonPath("$.department").isNotEmpty());
    }

    @Test
    void refusesHugeBodiesAndSharesOnlyHealth() throws Exception {
        send(post("/api/holidays"), "{\"name\":\"" + "x".repeat(70_000) + "\"}").andExpect(status().is(413));
        mvc.perform(get("/actuator/health/readiness")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP")).andExpect(jsonPath("$.components").doesNotExist());
        mvc.perform(get("/actuator/env").accept(MediaType.APPLICATION_JSON)).andExpect(status().isUnauthorized());
        send(get("/actuator/env")).andExpect(status().isForbidden());
    }
}
