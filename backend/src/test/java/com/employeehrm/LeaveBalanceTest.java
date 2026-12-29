package com.employeehrm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.employeehrm.model.Account;
import com.employeehrm.repository.AccountRepository;
import com.employeehrm.repository.HrTeamRepository;
import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

/** What each person can take in a year. Aisha (9) is a woman in the UAE, Ravi (4) a man in India. */
class LeaveBalanceTest extends ApiTestBase {
    private static final int RAVI = 4;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    HrTeamRepository team;

    @Autowired
    AccountRepository accounts;

    @Autowired
    PasswordEncoder passwords;

    private Map<String, Map<String, Object>> balances(String query) throws Exception {
        String body = send(get("/api/leaves?" + query)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        List<Map<String, Object>> found = JsonPath.read(body, "$.balances");
        return found.stream().collect(Collectors.toMap(balance -> (String) balance.get("kind"), balance -> balance));
    }

    private void has(Map<String, Object> balance, int total, int taken, int waiting, int left) {
        assertThat(balance).containsEntry("total", total).containsEntry("taken", taken).containsEntry("waiting", waiting).containsEntry("left", left);
    }

    private org.springframework.test.web.servlet.ResultActions compOff(int employee, int days) throws Exception {
        return send(put("/api/leaves/comp-off"), "{\"employeeId\":%d,\"year\":2027,\"days\":%d}".formatted(employee, days));
    }

    private void becomeLead(String country) throws Exception {
        var lead = team.findAll().stream().filter(one -> country.equals(one.getCountry())).findFirst().orElseThrow();
        Account account = new Account(lead);
        account.setPassword(passwords.encode("lead-password"), true);
        accounts.saveAndFlush(account);
        session = signIn(lead.getEmail(), "lead-password");
        choosePassword("lead-password");
    }

    @Test
    void theTableHoldsTheYearlyMost() {
        assertThat(jdbc.queryForList("select name || ' ' || days from leaves order by id", String.class)).containsExactly(
                "Comp off 0", "Annual leave 12", "Casual leave 6", "Optional holiday 3", "Paternity leave 2", "Maternity leave 182", "Sick leave 5", "Special occasion leave 2");
    }

    @Test
    void menSeePaternityAndWomenSeeMaternity() throws Exception {
        assertThat(balances("employeeId=" + RAVI)).hasSize(7).containsKey("Paternity leave").doesNotContainKey("Maternity leave");
        assertThat(balances("employeeId=" + AISHA)).hasSize(7).containsKey("Maternity leave").doesNotContainKey("Paternity leave");
        jdbc.update("update employees set gender = null where id = 13");
        assertThat(balances("employeeId=13")).hasSize(6).doesNotContainKeys("Maternity leave", "Paternity leave");
        rejected(leave(RAVI, "Maternity leave", "2027-02-01", "2027-02-02"), "kind", "only for female");
        rejected(leave(AISHA, "Paternity leave", "2027-02-01", "2027-02-02"), "kind", "only for male");
        rejected(leave(13, "Maternity leave", "2027-02-01", "2027-02-02"), "kind", "gender");
    }

    @Test
    void everyKindStopsAtItsLimit() throws Exception {
        rejected(leave(AISHA, "Casual leave", "2027-02-01", "2027-02-09"), "kind", "only 6");
        rejected(leave(AISHA, "Optional holiday", "2027-02-01", "2027-02-04"), "kind", "only 3");
        rejected(leave(AISHA, "Sick leave", "2027-02-01", "2027-02-08"), "kind", "only 5");
        rejected(leave(AISHA, "Special occasion leave", "2027-02-01", "2027-02-03"), "kind", "only 2");
        rejected(leave(RAVI, "Paternity leave", "2027-02-01", "2027-02-03"), "kind", "only 2");
        rejected(leave(AISHA, "Comp off", "2027-02-01", "2027-02-01"), "kind", "only 0");
        rejected(leave(AISHA, "Parental leave", "2027-02-01", "2027-02-01"), "kind", "from the list");
        leave(AISHA, "Sick leave", "2027-02-01", "2027-02-05").andExpect(status().isCreated());
        rejected(leave(AISHA, "Sick leave", "2027-02-08", "2027-02-08"), "kind", "only 0");
        leave(AISHA, "Sick leave", "2028-02-01", "2028-02-01").andExpect(status().isCreated()); // a new year starts again
    }

    /** 1 January to 1 July is 182 days, weekends and holidays included. */
    @Test
    void maternityLeaveIsTwentySixWeeks() throws Exception {
        rejected(leave(AISHA, "Maternity leave", "2027-01-01", "2027-07-02"), "kind", "needs 183");
        leave(AISHA, "Maternity leave", "2027-01-01", "2027-07-01").andExpect(status().isCreated());
        has(balances("year=2027&employeeId=" + AISHA).get("Maternity leave"), 182, 0, 182, 0);
    }

    @Test
    void takenPendingAndLeftAddUp() throws Exception {
        String saved = leave(AISHA, "Casual leave", "2027-03-01", "2027-03-03").andReturn().getResponse().getContentAsString();
        String request = "/api/leave-requests/" + JsonPath.<Integer>read(saved, "$.id");
        String query = "year=2027&employeeId=" + AISHA;
        has(balances(query).get("Casual leave"), 6, 0, 3, 3);
        send(put(request + "/status"), "{\"status\":\"approved\"}").andExpect(status().isOk());
        has(balances(query).get("Casual leave"), 6, 3, 0, 3);
        send(delete(request)).andExpect(status().isNoContent());
        has(balances(query).get("Casual leave"), 6, 0, 0, 6);
        int before = jdbc.queryForObject("select leave_taken from employees where id = 9", Integer.class);
        assertThat(balances("year=2026&employeeId=" + AISHA).get("Annual leave")).containsEntry("taken", before);
    }

    @Test
    void theirOwnHrSetsCompOff() throws Exception {
        becomeLead("India");
        compOff(RAVI, 3).andExpect(status().isOk()).andExpect(jsonPath("$.balances[0].total").value(3)).andExpect(jsonPath("$.balances[0].left").value(3));
        compOff(AISHA, 3).andExpect(status().isNotFound());
        send(get("/api/leaves?employeeId=" + AISHA)).andExpect(status().isNotFound());
        leave(RAVI, "Comp off", "2027-02-01", "2027-02-02").andExpect(status().isCreated());
        rejected(compOff(RAVI, 1), "days", "already used or asked for 2");
        rejected(compOff(RAVI, -1), "days", "zero or more");
        compOff(RAVI, 2).andExpect(jsonPath("$.balances[0].left").value(0));
        has(balances("year=2028&employeeId=" + RAVI).get("Comp off"), 0, 0, 0, 0); // set year by year
    }

    /** Never a sum over the people they look after. */
    @Test
    void hrSeesTheirOwnLeaveFirst() throws Exception {
        assertThat(balances("year=2026")).hasSize(6); // this login has no gender
        becomeLead("India");
        var own = balances("year=2026");
        assertThat(own).hasSize(7).containsKey("Maternity leave").doesNotContainKey("Paternity leave");
        has(own.get("Annual leave"), 12, 0, 0, 12);
        assertThat(own.values()).allSatisfy(balance -> assertThat(balance).containsEntry("taken", 0));
        send(get("/api/leaves")).andExpect(jsonPath("$.employeeId").value(32));
    }

    @Test
    void totalIsAlwaysTakenPlusAvailable() throws Exception {
        for (int id : jdbc.queryForList("select id from employees", Integer.class)) {
            for (int year = 2026; year <= 2027; year++) {
                assertThat(balances("year=" + year + "&employeeId=" + id).values()).as("employee " + id + " in " + year).allSatisfy(balance ->
                        assertThat((int) balance.get("total")).isEqualTo((int) balance.get("taken") + (int) balance.get("waiting") + (int) balance.get("left")));
            }
        }
    }

    @Test
    void employeesSeeOnlyTheirOwn() throws Exception {
        String temporary = createLogin(AISHA, "EMPLOYEE");
        session = signIn("aisha.khan@example.com", temporary);
        send(get("/api/leaves")).andExpect(status().isForbidden());
        choosePassword(temporary);
        send(get("/api/leaves")).andExpect(jsonPath("$.employeeId").value(AISHA)).andExpect(jsonPath("$.balances", hasSize(7)));
        send(get("/api/leaves?employeeId=" + RAVI)).andExpect(status().isNotFound());
        compOff(AISHA, 5).andExpect(status().isForbidden());
        send(get("/api/leaves?year=1")).andExpect(status().isBadRequest());
    }
}
