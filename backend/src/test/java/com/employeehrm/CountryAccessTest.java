package com.employeehrm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.employeehrm.config.HrTeamLogins;
import com.employeehrm.repository.AccountRepository;
import com.employeehrm.repository.HrTeamRepository;
import com.jayway.jsonpath.JsonPath;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

/** HR for one country never reaches anyone else. In the sample company, Ravi (4), Priyanka (13) and Vasudha (32), who runs HR there, are in India. */
class CountryAccessTest extends ApiTestBase {
    private static final int RAVI = 4;
    private static final int PRIYANKA = 13;
    private static final String PERSON = """
            {"name":"New Person","email":"new.person@example.com","title":"Analyst","department":"Finance","lead":"Helena","location":"%s",
             "type":"Permanent","format":"Office","status":"Active","start":"2020-01-06","salary":4000,"leaveTaken":0}""";

    @Autowired
    HrTeamRepository team;

    @Autowired
    AccountRepository accounts;

    @Autowired
    PasswordEncoder passwords;

    @Autowired
    JdbcTemplate jdbc;

    @TempDir
    Path folder;

    private List<String> handedOut;

    @BeforeEach
    void giveTheTeamLogins() throws Exception {
        makeLogins();
        handedOut = Files.readAllLines(folder.resolve("logins.csv"));
    }

    private void makeLogins() throws Exception {
        new HrTeamLogins(team, accounts, passwords, folder.resolve("logins.csv").toString()).run(null);
    }

    private void become(String country) throws Exception {
        String[] login = handedOut.stream().map(line -> line.split(",")).filter(line -> line[1].equals(country)).findFirst().orElseThrow();
        session = signIn(login[2], login[3]);
        send(get("/api/employees")).andExpect(status().isForbidden()); // nothing until the password is replaced
        choosePassword(login[3]);
    }

    private String body(String path) throws Exception {
        return send(get("/api/" + path)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
    }

    @Test
    void everyoneInTheTeamGetsOneLogin() throws Exception {
        assertThat(handedOut).hasSize(24);
        assertThat(handedOut.stream().skip(1).map(line -> line.split(",")[3])).doesNotHaveDuplicates().allMatch(password -> password.matches("(\\w{4}-){3}\\w{4}"));
        makeLogins();
        assertThat(Files.readAllLines(folder.resolve("logins.csv"))).isEqualTo(handedOut);
    }

    @Test
    void leadsOnlySeeTheirCountry() throws Exception {
        leave(RAVI, "Sick leave", "2027-02-01", "2027-02-02").andExpect(status().isCreated());
        leave(AISHA, "Sick leave", "2027-02-01", "2027-02-02").andExpect(status().isCreated());
        become("India");
        send(get("/api/session")).andExpect(jsonPath("$.account.country").value("India"));
        send(get("/api/employees")).andExpect(jsonPath("$.total").value(3)).andExpect(jsonPath("$.items", hasSize(3)));
        send(get("/api/employees").param("q", "Aisha")).andExpect(jsonPath("$.total").value(0));
        send(get("/api/employees/" + RAVI)).andExpect(status().isOk());
        send(get("/api/employees/" + AISHA)).andExpect(status().isNotFound());

        int working = jdbc.queryForObject("select count(*) from employees where location like '%, India' and start_date <= current_date and (last_day is null or last_day >= current_date)", Integer.class);
        String summary = body("employees/summary");
        assertThat(JsonPath.<Integer>read(summary, "$.headcount")).isEqualTo(working);
        assertThat(JsonPath.<List<String>>read(summary, "$.newest[*].location")).hasSize(3).allMatch(place -> place.endsWith(", India"));
        for (String split : List.of("formats", "types")) {
            assertThat(JsonPath.<java.util.Map<String, Integer>>read(summary, "$." + split).values().stream().mapToInt(Integer::intValue).sum()).isEqualTo(working);
        }
        assertThat(JsonPath.<List<Integer>>read(body("leave-requests"), "$[*].employeeId")).isNotEmpty().allMatch(id -> id == RAVI || id == PRIYANKA);
    }

    @Test
    void reportsAndCalendarStayInTheCountry() throws Exception {
        LocalDate started = jdbc.queryForObject("select start_date from employees where id = ?", LocalDate.class, AISHA);
        String day = "calendar/" + started + "?types=start";
        assertThat(body(day)).contains("Aisha Khan");
        List<String> others = jdbc.queryForList("select name from employees where location not like '%, India'", String.class);
        List<String> reports = List.of("employees", "pay", "movement", "balances", "attendance", "leave");
        String range = "?from=2000-01-01&to=2030-12-31";
        for (String report : reports) assertThat(others).as(report).anyMatch(body("reports/" + report + range)::contains);

        become("India");
        assertThat(body(day)).doesNotContain("Aisha Khan");
        assertThat(body("calendar?from=" + started + "&to=" + started)).doesNotContain("\"start\"");
        for (String report : reports) {
            String shown = body("reports/" + report + range);
            assertThat(others).as(report).noneMatch(shown::contains);
            var file = send(get("/api/reports/" + report + "/file" + range)).andReturn();
            if (file.getRequest().isAsyncStarted()) file = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch(file)).andReturn();
            String saved = file.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
            assertThat(saved).as(report).isNotBlank();
            assertThat(others).as(report + " file").noneMatch(saved::contains);
        }
        assertThat(body("reports/pay")).contains("Ravi Menon", "Priyanka Nair");
    }

    @Test
    void leadsCannotChangeAnyoneElse() throws Exception {
        String request = leave(AISHA, "Sick leave", "2027-02-01", "2027-02-02").andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(request, "$.id");
        become("India");
        send(put("/api/employees/" + AISHA), PERSON.formatted("Pune, India")).andExpect(status().isNotFound());
        send(delete("/api/employees/" + AISHA)).andExpect(status().isNotFound());
        rejected(leave(AISHA, "Sick leave", "2027-03-01", "2027-03-02"), "employeeId", "who the leave is for");
        send(put("/api/leave-requests/" + id + "/status"), "{\"status\":\"approved\"}").andExpect(status().isNotFound());
        send(delete("/api/leave-requests/" + id)).andExpect(status().isNotFound());
        send(get("/api/employees/" + AISHA + "/login")).andExpect(status().isNotFound());
        send(post("/api/employees/" + AISHA + "/login"), "{\"role\":\"EMPLOYEE\"}").andExpect(status().isNotFound());
        send(delete("/api/employees/" + AISHA + "/login")).andExpect(status().isNotFound());
        send(get("/api/hr-team")).andExpect(status().isForbidden());
        send(post("/api/holidays"), "{\"name\":\"Extra\",\"date\":\"2027-05-05\",\"yearly\":false,\"country\":\"India\"}").andExpect(status().isForbidden());
        send(delete("/api/holidays/3")).andExpect(status().isForbidden());
        send(get("/api/holidays")).andExpect(jsonPath("$", hasSize(35))).andExpect(jsonPath("$[?(@.country != '' && @.country != 'India')]", hasSize(0)));
    }

    @Test
    void leadsManageTheirOwnCountry() throws Exception {
        become("India");
        send(post("/api/employees"), PERSON.formatted("Pune, India")).andExpect(status().isCreated());
        leave(RAVI, "Sick leave", "2027-03-01", "2027-03-02").andExpect(status().isCreated());
        createLogin(RAVI, "EMPLOYEE");
        send(delete("/api/employees/" + RAVI + "/login")).andExpect(status().isNoContent());
    }

    @Test
    void leadsCannotMovePeopleAcrossBorders() throws Exception {
        become("India");
        for (String place : List.of("Dubai, UAE", "India, UAE", "Pune", "Pune, india")) {
            // Tests share one transaction, so a refused person is only undone at the end. Give each their own email.
            String person = PERSON.formatted(place).replace("new.person", "person" + place.replaceAll("\\W", ""));
            rejected(send(post("/api/employees"), person), "location", "must be in India");
        }
        rejected(send(put("/api/employees/" + RAVI), PERSON.formatted("Dubai, UAE")), "location", "must be in India");
    }

    @Test
    void leadsCannotGainWiderAccess() throws Exception {
        createLogin(PRIYANKA, "HR");
        become("India");
        rejected(send(post("/api/employees/" + RAVI + "/login"), "{\"role\":\"HR\"}"), "role", "Only HR for all countries");
        rejected(send(post("/api/employees/" + PRIYANKA + "/login"), "{\"role\":\"EMPLOYEE\"}"), "role", "has HR access");
        rejected(send(delete("/api/employees/" + PRIYANKA + "/login")), "role", "has HR access");
        rejected(send(put("/api/employees/" + PRIYANKA), PERSON.formatted("Pune, India")), "id", "has HR access");
        rejected(send(delete("/api/employees/" + PRIYANKA)), "id", "has HR access");
    }

    @Test
    void anHrLoginMadeAgainKeepsItsCountry() throws Exception {
        send(delete("/api/employees/32/login")).andExpect(status().isNoContent());
        String temporary = createLogin(32, "HR");
        session = signIn("vasudha.ramanathan@example.com", temporary);
        choosePassword(temporary);
        send(get("/api/session")).andExpect(jsonPath("$.account.country").value("India"));
        send(get("/api/employees")).andExpect(jsonPath("$.total").value(3));
    }

    /** Vasudha (32) leads India; Eleanor (25) is the global head. */
    @Test
    void hrTakesLeaveButNeverApprovesTheirOwn() throws Exception {
        become("India");
        String saved = leave(32, "Casual leave", "2027-03-01", "2027-03-02").andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("pending")).andExpect(jsonPath("$.hr").value(true)).andReturn().getResponse().getContentAsString();
        String request = "/api/leave-requests/" + JsonPath.<Integer>read(saved, "$.id");
        rejected(send(put(request + "/status"), "{\"status\":\"approved\"}"), "status", "your own leave");
        rejected(send(put("/api/leaves/comp-off"), "{\"employeeId\":32,\"year\":2027,\"days\":5}"), "days", "your own comp off");
        rejected(send(put("/api/employees/32"), PERSON.formatted("Pune, India")), "id", "has HR access");
        var lead = session;

        become("All countries");
        send(put(request + "/status"), "{\"status\":\"approved\"}").andExpect(status().isOk());
        send(put("/api/leaves/comp-off"), "{\"employeeId\":32,\"year\":2027,\"days\":2}").andExpect(status().isOk());
        String own = leave(25, "Casual leave", "2027-03-01", "2027-03-02").andReturn().getResponse().getContentAsString();
        String ownRequest = "/api/leave-requests/" + JsonPath.<Integer>read(own, "$.id");
        rejected(send(put(ownRequest + "/status"), "{\"status\":\"approved\"}"), "status", "your own leave");
        send(delete(ownRequest)).andExpect(status().isNoContent()); // still waiting, so it can be taken back

        session = lead;
        rejected(send(delete(request)), "status", "already decided");
    }

    /** Eleanor (25) works from the UK, but Harriet, who leads HR there, isn't above her. */
    @Test
    void aLeadCannotDecideForOtherHr() throws Exception {
        String saved = leave(25, "Casual leave", "2027-03-01", "2027-03-02").andReturn().getResponse().getContentAsString();
        String request = "/api/leave-requests/" + JsonPath.<Integer>read(saved, "$.id");
        become("UK");
        rejected(send(put(request + "/status"), "{\"status\":\"approved\"}"), "status", "has HR access");
        rejected(send(delete(request)), "status", "has HR access");
        rejected(send(put("/api/leaves/comp-off"), "{\"employeeId\":25,\"year\":2027,\"days\":5}"), "days", "has HR access");
    }

    /** Holi, Tuesday 23 March 2027, is free in India but not in the UAE. Good Friday that week is a holiday in India too. */
    @Test
    void onlyTheirOwnCountrysHolidaysAreFree() throws Exception {
        rejected(leave(13, "Casual leave", "2027-03-23", "2027-03-23"), "to", "weekends or holidays");
        leave(AISHA, "Casual leave", "2027-03-23", "2027-03-23").andExpect(status().isCreated()).andExpect(jsonPath("$.country").value("UAE"));
        leave(13, "Casual leave", "2027-03-22", "2027-03-26").andExpect(status().isCreated());
        send(get("/api/leaves?employeeId=13&year=2027")).andExpect(jsonPath("$.balances[?(@.kind == 'Casual leave')].waiting").value(3));
        send(get("/api/reports/leave?from=2027-03-22&to=2027-03-26")).andExpect(jsonPath("$.rows[?(@.from == '2027-03-22')].days").value(3));
    }

    @Test
    void attendanceStaysInTheirCountry() throws Exception {
        become("India");
        send(get("/api/attendance?date=2026-12-01")).andExpect(jsonPath("$.total").value(3)).andExpect(jsonPath("$.items", hasSize(3)));
        send(get("/api/attendance?date=2026-12-01&q=Aisha")).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void theGlobalHeadSeesEveryone() throws Exception {
        become("All countries");
        send(get("/api/session")).andExpect(jsonPath("$.account.country").doesNotExist());
        send(get("/api/employees")).andExpect(jsonPath("$.total").value(47));
        send(get("/api/employees/" + AISHA)).andExpect(status().isOk());
        send(get("/api/hr-team")).andExpect(jsonPath("$", hasSize(23)));
        send(delete("/api/holidays/3")).andExpect(status().isNoContent());
        createLogin(RAVI, "HR");
    }
}
