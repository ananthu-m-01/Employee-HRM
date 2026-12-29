package com.employeehrm;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

class ApiTest extends ApiTestBase {
    private static final String PERSON = """
            {"name":" Test Person ","email":"Test.Person@Example.com","title":"Analyst","department":"Finance","lead":"Helena","location":"Kochi, India",
             "type":"Probation","format":"Office","status":"Onboarding","start":"2026-12-24","salary":4000.5,"leaveTaken":0}""";
    private static final int ETHAN = 20;

    @Test
    void startsWithTheSampleCompany() throws Exception {
        send(get("/api/employees")).andExpect(status().isOk()).andExpect(jsonPath("$.items", hasSize(47))).andExpect(jsonPath("$.total").value(47));
        send(get("/api/employees/1")).andExpect(jsonPath("$.name").value("Eliana Brooks")).andExpect(jsonPath("$.start").value("2026-12-21")).andExpect(jsonPath("$.lastDay").doesNotExist());
        send(get("/api/employees/10")).andExpect(jsonPath("$.name").value("Tomás Silva"));
        send(get("/api/leave-requests")).andExpect(jsonPath("$", hasSize(9)));
        send(get("/api/holidays")).andExpect(jsonPath("$", hasSize(443)));
    }

    @Test
    void addsCleansAndRemovesAnEmployee() throws Exception {
        send(post("/api/employees"), PERSON).andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(org.hamcrest.Matchers.greaterThan(47)))
                .andExpect(jsonPath("$.name").value("Test Person")).andExpect(jsonPath("$.email").value("test.person@example.com"));
        rejected(send(post("/api/employees"), PERSON), "email", "already uses");
        send(delete("/api/employees/4")).andExpect(status().isNoContent());
        send(get("/api/employees")).andExpect(jsonPath("$.total").value(47));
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
        leave(AISHA, "Annual leave", "2027-12-27", "2027-12-29").andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("pending"));
    }

    @Test
    void enforcesLeaveRules() throws Exception {
        rejected(leave(AISHA, "Annual leave", "2027-02-05", "2027-02-01"), "to", "before the first day");
        rejected(leave(AISHA, "Sick leave", "2026-12-25", "2026-12-27"), "to", "weekends or holidays");
        rejected(leave(AISHA, "Unpaid leave", "2027-01-04", "9999-01-01"), "to", "up to a year");
        rejected(leave(AISHA, "Annual leave", "2027-01-04", "2027-03-05"), "kind", "only 12");
        rejected(leave(4, "Sick leave", "2026-12-31", "2027-01-04"), "from", "already has leave");
        rejected(leave(1, "Sick leave", "2026-12-01", "2026-12-02"), "from", "starts on 21 December 2026");
        rejected(leave(ETHAN, "Sick leave", "2026-12-30", "2027-01-04"), "to", "31 December 2026");
        rejected(leave(999, "Sick leave", "2027-02-01", "2027-02-02"), "employeeId", "who the leave is for");
        leave(AISHA, "Unpaid leave", "2027-01-04", "2027-03-05").andExpect(status().isCreated());
    }

    /** 11 of the 12 days are used first. Christmas Day 2028 is a Monday, so it is free. */
    @Test
    void holidaysDoNotUseLeave() throws Exception {
        leave(AISHA, "Annual leave", "2028-12-07", "2028-12-21").andExpect(status().isCreated());
        rejected(leave(AISHA, "Annual leave", "2028-12-22", "2028-12-26"), "kind", "needs 2 annual");
        send(post("/api/holidays"), """
                {"name":"Extra","date":"2028-12-22","yearly":false,"country":"Japan"}""").andExpect(status().isCreated());
        rejected(leave(AISHA, "Annual leave", "2028-12-22", "2028-12-26"), "kind", "needs 2 annual"); // she isn't in Japan
        send(post("/api/holidays"), """
                {"name":"Extra","date":"2028-12-22","yearly":false,"country":"UAE"}""").andExpect(status().isCreated());
        rejected(leave(AISHA, "Annual leave", "2028-12-22", "2028-12-27"), "kind", "needs 2 annual");
        rejected(leave(AISHA, "Annual leave", "2028-12-22", "2028-12-25"), "to", "weekends or holidays");
        leave(AISHA, "Annual leave", "2028-12-22", "2028-12-26").andExpect(status().isCreated());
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
        send(delete("/api/holidays/3")).andExpect(status().isNoContent());
        send(delete("/api/holidays/3")).andExpect(status().isNotFound());
    }
}
