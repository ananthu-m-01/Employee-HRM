package com.employeehrm;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.employeehrm.config.HrTeamLogins;
import com.employeehrm.exception.UnavailableException;
import com.employeehrm.repository.AccountRepository;
import com.employeehrm.repository.HrTeamRepository;
import com.employeehrm.service.ask.Field;
import com.employeehrm.service.ask.QuestionPlan;
import com.employeehrm.service.ask.QuestionPlan.Answer;
import com.employeehrm.service.ask.QuestionPlan.Condition;
import com.employeehrm.service.ask.QuestionPlan.Operator;
import com.employeehrm.service.ask.QuestionReader;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

/** What happens to a plan once Claude has chosen it. */
class QuestionTest extends ApiTestBase {
    @MockitoBean
    QuestionReader reader;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    EntityManager entities;

    @Autowired
    HrTeamRepository team;

    @Autowired
    AccountRepository accounts;

    @Autowired
    PasswordEncoder passwords;

    private static Condition where(Field field, Operator operator, String... values) {
        return new Condition(field, operator, List.of(values));
    }

    private static QuestionPlan plan(Answer answer, Field measure, Field groupBy, String from, String to, Condition... conditions) {
        return new QuestionPlan("", "Read as asked.", answer, Optional.ofNullable(measure), Optional.ofNullable(groupBy), List.of(conditions), List.of(), Optional.empty(), false, 0, from, to, false);
    }

    private static QuestionPlan list(Condition... conditions) {
        return plan(Answer.LIST, null, null, "", "", conditions);
    }

    private ResultActions ask(QuestionPlan plan) throws Exception {
        when(reader.read(any(), any(), any(), any())).thenReturn(plan);
        return send(post("/api/questions"), "{\"question\":\"Anything\"}");
    }

    @Test
    void listsWhoHasLeaveLeftWithTheQuery() throws Exception {
        ask(list(where(Field.COUNTRY, Operator.IS, "india"), where(Field.ANNUAL_LEAVE_LEFT, Operator.MORE_THAN, "3")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.understood").value("Read as asked."))
                .andExpect(jsonPath("$.columns[*].label", is(List.of("Name", "Country", "Annual leave left"))))
                .andExpect(jsonPath("$.rows", not(hasSize(0)))).andExpect(jsonPath("$.rows[*].country", everyItem(is("India"))))
                .andExpect(jsonPath("$.query", containsString("lower(e.country) in ('india')"))).andExpect(jsonPath("$.query", containsString("annual_leave.days_left > 3")));
    }

    /** The view must agree with LeaveRules for everyone and every kind. */
    @Test
    void leaveLeftMatchesTheLeavePage() throws Exception {
        int year = LocalDate.now().getYear();
        entities.flush();
        send(put("/api/leaves/comp-off"), "{\"employeeId\":%d,\"year\":%d,\"days\":4}".formatted(AISHA, year)).andExpect(status().isOk());
        jdbc.update("insert into holidays (name, holiday_date, yearly, country) values ('Leap', date '2024-02-29', true, ''), ('Once', ?, false, 'UAE')", LocalDate.of(year, 6, 16));
        jdbc.update("insert into leave_requests (employee_id, kind, from_date, to_date, status) values (?, 'Sick leave', ?, ?, 'approved'), (?, 'Casual leave', ?, ?, 'pending'), (?, 'Maternity leave', ?, ?, 'approved'), (?, 'Sick leave', ?, ?, 'declined')",
                AISHA, LocalDate.of(year, 2, 25), LocalDate.of(year, 3, 2), AISHA, LocalDate.of(year, 6, 14), LocalDate.of(year, 6, 18),
                AISHA, LocalDate.of(year, 10, 1), LocalDate.of(year + 1, 3, 31), AISHA, LocalDate.of(year, 7, 1), LocalDate.of(year, 7, 3));
        entities.flush();
        entities.clear();
        int compared = 0;
        for (Integer id : jdbc.queryForList("select id from employees", Integer.class)) {
            String body = send(get("/api/leaves?employeeId=" + id + "&year=" + year)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            List<Map<String, Object>> balances = JsonPath.read(body, "$.balances");
            assertEquals(balances.size(), jdbc.queryForObject("select count(*) from leave_left where employee_id = ?", Integer.class, id));
            for (Map<String, Object> balance : balances) {
                var row = jdbc.queryForMap("select allowance, used, days_left from leave_left where employee_id = ? and kind = ?", id, balance.get("kind"));
                String where = id + " " + balance;
                assertEquals(((Number) balance.get("total")).intValue(), ((Number) row.get("allowance")).intValue(), where);
                assertEquals(((Number) balance.get("taken")).intValue() + ((Number) balance.get("waiting")).intValue(), ((Number) row.get("used")).intValue(), where);
                assertEquals(((Number) balance.get("left")).intValue(), ((Number) row.get("days_left")).intValue(), where);
                compared++;
            }
        }
        assertTrue(compared > 100);
    }

    @ParameterizedTest
    @EnumSource(Field.class)
    void everyFieldCanBeListedSortedAndGrouped(Field field) throws Exception {
        String today = LocalDate.now().toString();
        ask(new QuestionPlan("", "x", Answer.LIST, Optional.empty(), Optional.empty(), List.of(where(field, Operator.IS_NOT_EMPTY)), List.of(field), Optional.of(field), true, 5, today, today, true))
                .andExpect(status().isOk()).andExpect(jsonPath("$.query", containsString("limit 5")));
        boolean text = List.of(Field.NAME, Field.TITLE, Field.DEPARTMENT, Field.LEAD, Field.COUNTRY, Field.LOCATION, Field.CONTRACT, Field.WORKING_FORMAT, Field.STATUS, Field.GENDER).contains(field);
        if (text) {
            ask(plan(Answer.COUNT, null, field, "", "")).andExpect(status().isOk()).andExpect(jsonPath("$.rows[0].result").isNumber());
        } else if (field != Field.START_DATE && field != Field.LAST_DAY) {
            for (Answer answer : List.of(Answer.AVERAGE, Answer.TOTAL, Answer.HIGHEST, Answer.LOWEST)) {
                ask(plan(answer, field, null, today, today)).andExpect(status().isOk()).andExpect(jsonPath("$.rows", hasSize(1)));
                ask(plan(answer, field, Field.DEPARTMENT, today, today)).andExpect(status().isOk());
            }
        }
    }

    @Test
    void countsAttendanceInThePeriod() throws Exception {
        jdbc.update("insert into attendance (employee_id, work_date, check_in, check_out) values (?, date '2027-02-01', time '10:00:00', time '18:00:00'), (?, date '2027-02-02', time '10:00:00', time '18:00:00')", AISHA, AISHA);
        ask(plan(Answer.LIST, null, null, "2027-02-01", "2027-02-02", where(Field.DAYS_LATE, Operator.AT_LEAST, "1"))).andExpect(jsonPath("$.rows", hasSize(1)))
                .andExpect(jsonPath("$.rows[0].name").value("Aisha Khan")).andExpect(jsonPath("$.rows[0].days_late").value(2)).andExpect(jsonPath("$.query", containsString("between date '2027-02-01' and date '2027-02-02'")));
        ask(plan(Answer.COUNT, null, null, "2027-02-03", "2027-02-03", where(Field.DAYS_LATE, Operator.AT_LEAST, "1"))).andExpect(jsonPath("$.rows[0].result").value(0));
    }

    /** Values are never part of the SQL, whatever they hold. */
    @Test
    void valuesCannotChangeTheQuery() throws Exception {
        int before = jdbc.queryForObject("select count(*) from employees", Integer.class);
        ask(list(where(Field.NAME, Operator.IS, "x'); delete from employees; --"))).andExpect(status().isOk()).andExpect(jsonPath("$.rows", hasSize(0)))
                .andExpect(jsonPath("$.query", containsString("'x''); delete from employees; --'")));
        ask(list(where(Field.NAME, Operator.CONTAINS, "%"))).andExpect(status().isOk()).andExpect(jsonPath("$.rows", hasSize(0)));
        ask(list(where(Field.NAME, Operator.IS, "is it? yes"), where(Field.MONTHLY_PAY, Operator.MORE_THAN, "1"))).andExpect(jsonPath("$.query", containsString("'is it? yes'"))).andExpect(jsonPath("$.query", containsString("e.salary > 1")));
        assertEquals(before, jdbc.queryForObject("select count(*) from employees", Integer.class));
    }

    @Test
    void plansThatMakeNoSenseAreNotRun() throws Exception {
        for (QuestionPlan plan : List.of(
                list(where(Field.MONTHLY_PAY, Operator.MORE_THAN, "1 or 1=1")), list(where(Field.MONTHLY_PAY, Operator.MORE_THAN)), list(where(Field.NAME, Operator.MORE_THAN, "a")),
                list(where(Field.START_DATE, Operator.AT_LEAST, "2026-02-31")), list(where(Field.DAYS_LATE, Operator.AT_LEAST, "1")), plan(Answer.AVERAGE, null, null, "", ""),
                plan(Answer.COUNT, null, Field.MONTHLY_PAY, "", ""))) {
            ask(plan).andExpect(status().isOk()).andExpect(jsonPath("$.problem", containsString("another way"))).andExpect(jsonPath("$.query").doesNotExist());
        }
        ask(new QuestionPlan("There is no record of shoe sizes.", "", Answer.LIST, Optional.empty(), Optional.empty(), List.of(), List.of(), Optional.empty(), false, 0, "", "", false))
                .andExpect(jsonPath("$.problem").value("There is no record of shoe sizes.")).andExpect(jsonPath("$.rows").doesNotExist());
    }

    /** HR for one country can't get past it by asking. */
    @Test
    void staysInTheCountryHrCovers(@TempDir Path folder) throws Exception {
        Path file = folder.resolve("logins.csv");
        new HrTeamLogins(team, accounts, passwords, file.toString()).run(null);
        String[] login = Files.readAllLines(file).stream().map(line -> line.split(",")).filter(line -> line[1].equals("India")).findFirst().orElseThrow();
        session = signIn(login[2], login[3]);
        choosePassword(login[3]);
        ask(list()).andExpect(status().isOk()).andExpect(jsonPath("$.country").value("India")).andExpect(jsonPath("$.query", containsString("e.country = 'India'")));
        ask(list(where(Field.COUNTRY, Operator.IS, "India", "UAE", "USA"))).andExpect(jsonPath("$.rows", not(hasSize(0)))).andExpect(jsonPath("$.rows[*].country", everyItem(is("India"))));
        ask(list(where(Field.COUNTRY, Operator.IS_NOT, "India"))).andExpect(jsonPath("$.rows", hasSize(0)));
        ask(plan(Answer.COUNT, null, Field.COUNTRY, "", "")).andExpect(jsonPath("$.rows", hasSize(1)));
    }

    @Test
    @SuppressWarnings("unchecked")
    void onlyNamesOfPlacesAndDepartmentsGoWithTheQuestion() throws Exception {
        ask(list());
        ArgumentCaptor<List<String>> countries = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<List<String>> departments = ArgumentCaptor.forClass(List.class);
        verify(reader).read(any(), any(), countries.capture(), departments.capture());
        assertEquals(jdbc.queryForList("select distinct country from employees order by 1", String.class), countries.getValue());
        assertEquals(jdbc.queryForList("select distinct department from employees order by 1", String.class), departments.getValue());
    }

    @Test
    void employeesCannotAsk() throws Exception {
        String temporary = createLogin(AISHA, "EMPLOYEE");
        session = signIn("aisha.khan@example.com", temporary);
        choosePassword(temporary);
        send(post("/api/questions"), "{\"question\":\"Who earns the most?\"}").andExpect(status().isForbidden());
        verifyNoInteractions(reader);
    }

    @Test
    void saysWhenClaudeIsNotAnswering() throws Exception {
        when(reader.read(any(), any(), any(), any())).thenThrow(new UnavailableException("Not set up."));
        send(post("/api/questions"), "{\"question\":\"Anything\"}").andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.message").value("Not set up."));
        rejected(send(post("/api/questions"), "{\"question\":\"  \"}"), "question", "Type a question");
    }
}
