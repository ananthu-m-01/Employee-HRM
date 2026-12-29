package com.employeehrm;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/** Runs against the sample company in an in-memory database. Each test is rolled back. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ApiTest {
    private static final String PERSON = """
            {"name":" Test Person ","email":"Test.Person@Example.com","title":"Analyst","department":"Finance","lead":"Helena","location":"Kochi, India",
             "type":"Probation","format":"Office","status":"Onboarding","start":"2026-12-24","salary":4000.5,"leaveTaken":0}""";
    private static final int AISHA = 9;
    private static final int ETHAN = 20;

    @Autowired
    private MockMvc mvc;

    private ResultActions send(MockHttpServletRequestBuilder request, String json) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions leave(int employee, String kind, String from, String to) throws Exception {
        return send(post("/api/leave-requests"), """
                {"employeeId":%d,"kind":"%s","from":"%s","to":"%s","status":"approved"}""".formatted(employee, kind, from, to));
    }

    private void rejected(ResultActions result, String field, String message) throws Exception {
        result.andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors." + field, containsString(message)));
    }

    @Test
    void startsWithTheSampleCompany() throws Exception {
        mvc.perform(get("/api/employees")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(24)))
                .andExpect(jsonPath("$[0].name").value("Eliana Brooks")).andExpect(jsonPath("$[0].start").value("2026-12-21"))
                .andExpect(jsonPath("$[0].lastDay").doesNotExist()).andExpect(jsonPath("$[9].name").value("Tomás Silva"));
        mvc.perform(get("/api/leave-requests")).andExpect(jsonPath("$", hasSize(9)));
        mvc.perform(get("/api/holidays")).andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void addsCleansAndRemovesAnEmployee() throws Exception {
        send(post("/api/employees"), PERSON).andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(org.hamcrest.Matchers.greaterThan(24)))
                .andExpect(jsonPath("$.name").value("Test Person")).andExpect(jsonPath("$.email").value("test.person@example.com"));
        rejected(send(post("/api/employees"), PERSON), "email", "already uses");
        mvc.perform(delete("/api/employees/4")).andExpect(status().isNoContent());
        mvc.perform(get("/api/employees")).andExpect(jsonPath("$", hasSize(24)));
    }

    @Test
    void rejectsBadEmployeeDetails() throws Exception {
        rejected(send(post("/api/employees"), PERSON.replace("\"Analyst\"", "\" \"")), "title", "job title");
        rejected(send(post("/api/employees"), PERSON.replace("4000.5", "0")), "salary", "above zero");
        rejected(send(post("/api/employees"), PERSON.replace("\"Office\"", "\"Moon\"")), "format", "from the list");
        rejected(send(post("/api/employees"), PERSON.replace("\"leaveTaken\"", "\"birthday\":\"2027-01-01\",\"leaveTaken\"")), "birthday", "before their start");
        rejected(send(post("/api/employees"), PERSON.replace("Onboarding", "Offboarding")), "lastDay", "last working day");
        send(post("/api/employees"), PERSON.replace("2026-12-24", "tomorrow")).andExpect(status().isBadRequest());
        send(put("/api/employees/999"), PERSON).andExpect(status().isNotFound());
    }

    @Test
    void offboardsAndCancels() throws Exception {
        String leaving = PERSON.replace("\"Onboarding\"", "\"Offboarding\",\"lastDay\":\"2027-01-15\"");
        send(put("/api/employees/9"), leaving).andExpect(status().isOk()).andExpect(jsonPath("$.lastDay").value("2027-01-15"));
        send(put("/api/employees/9"), leaving.replace("Offboarding", "Active")).andExpect(jsonPath("$.lastDay").doesNotExist());
    }

    @Test
    void newLeaveIsPendingWhateverIsSent() throws Exception {
        leave(AISHA, "Annual leave", "2026-12-24", "2026-12-29").andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("pending"));
    }

    @Test
    void enforcesLeaveRules() throws Exception {
        rejected(leave(AISHA, "Annual leave", "2027-02-05", "2027-02-01"), "to", "before the first day");
        rejected(leave(AISHA, "Sick leave", "2026-12-25", "2026-12-27"), "to", "weekends or holidays");
        rejected(leave(AISHA, "Unpaid leave", "2027-01-04", "9999-01-01"), "to", "up to a year");
        rejected(leave(AISHA, "Annual leave", "2027-01-04", "2027-03-05"), "kind", "only 25");
        rejected(leave(4, "Sick leave", "2026-12-31", "2027-01-04"), "from", "already has leave");
        rejected(leave(1, "Sick leave", "2026-12-01", "2026-12-02"), "from", "starts on 21 December 2026");
        rejected(leave(ETHAN, "Sick leave", "2026-12-30", "2027-01-04"), "to", "31 December 2026");
        rejected(leave(999, "Sick leave", "2027-02-01", "2027-02-02"), "employeeId", "who the leave is for");
        leave(AISHA, "Unpaid leave", "2027-01-04", "2027-03-05").andExpect(status().isCreated());
    }

    /** Aisha has 8 days left in 2026: 24 and 28 to 31 December use 5, because Christmas Day is free. */
    @Test
    void holidaysDoNotUseLeave() throws Exception {
        leave(AISHA, "Annual leave", "2026-12-14", "2026-12-23").andExpect(status().isCreated());
        rejected(leave(AISHA, "Annual leave", "2026-12-24", "2026-12-25"), "kind", "needs 1 annual");
        send(post("/api/holidays"), """
                {"name":"Extra","date":"2026-12-24","yearly":false,"country":"Japan"}""").andExpect(status().isCreated());
        leave(AISHA, "Annual leave", "2026-12-24", "2026-12-28").andExpect(status().isBadRequest());
        rejected(leave(AISHA, "Annual leave", "2026-12-24", "2026-12-25"), "to", "weekends or holidays");
    }

    @Test
    void decidesAndRechecksADeclinedRequest() throws Exception {
        send(put("/api/leave-requests/1/status"), "{\"status\":\"declined\"}").andExpect(jsonPath("$.status").value("declined"));
        leave(4, "Sick leave", "2026-12-29", "2026-12-30").andExpect(status().isCreated());
        rejected(send(put("/api/leave-requests/1/status"), "{\"status\":\"pending\"}"), "from", "already has leave");
        send(put("/api/leave-requests/1/status"), "{\"status\":\"maybe\"}").andExpect(status().isBadRequest());
        send(put("/api/leave-requests/2/status"), "{\"status\":\"approved\"}").andExpect(jsonPath("$.status").value("approved"));
        send(put("/api/leave-requests/2/status"), "{\"status\":\"pending\"}").andExpect(jsonPath("$.status").value("pending"));
    }

    @Test
    void managesHolidays() throws Exception {
        String christmas = """
                {"name":"christmas day","date":"2026-12-25","yearly":true,"country":""}""";
        rejected(send(post("/api/holidays"), christmas), "name", "already on that date");
        send(put("/api/holidays/3"), christmas).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("christmas day"));
        mvc.perform(delete("/api/holidays/3")).andExpect(status().isNoContent());
        mvc.perform(delete("/api/holidays/3")).andExpect(status().isNotFound());
    }
}
