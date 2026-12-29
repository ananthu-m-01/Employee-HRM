package com.employeehrm;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** Who can sign in, and what each role can see and change. */
class AccessTest extends ApiTestBase {
    private static final String AISHA_EMAIL = "aisha.khan@example.com";
    private static final String AISHA_DETAILS = """
            {"name":"Aisha Khan","email":"%s","title":"Lead","department":"Sales","lead":"Amelia","location":"Dubai, UAE",
             "type":"Permanent","format":"Office","status":"Active","start":"2019-11-04","salary":99999,"leaveTaken":0}""";

    private void becomeAisha() throws Exception {
        String temporary = createLogin(AISHA, "EMPLOYEE");
        session = signIn(AISHA_EMAIL, temporary);
        choosePassword(temporary);
    }

    @Test
    void nothingIsVisibleWithoutSigningIn() throws Exception {
        for (String path : new String[] {"employees", "leave-requests", "holidays", "employees/9/login"}) {
            mvc.perform(get("/api/" + path)).andExpect(status().isUnauthorized());
        }
        mvc.perform(get("/api/session")).andExpect(status().isOk()).andExpect(jsonPath("$.account").doesNotExist());
    }

    @Test
    void changesNeedTheCsrfToken() throws Exception {
        mvc.perform(delete("/api/holidays/3").cookie(session)).andExpect(status().isForbidden());
        mvc.perform(post("/api/session").contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
    }

    @Test
    void employeesOnlySeeThemselves() throws Exception {
        leave(AISHA, "Sick leave", "2027-02-01", "2027-02-02");
        becomeAisha();
        send(get("/api/session")).andExpect(jsonPath("$.account.role").value("EMPLOYEE")).andExpect(jsonPath("$.account.employeeId").value(AISHA));
        send(get("/api/employees?q=Tom")).andExpect(status().isOk()).andExpect(jsonPath("$.items", hasSize(1))).andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.items[0].id").value(AISHA));
        for (String path : new String[] {"employees/4", "employees/summary", "calendar?from=2026-12-01&to=2026-12-31", "calendar/2026-12-01?types=start", "reports/pay", "reports/pay/file", "hr-team"}) {
            send(get("/api/" + path)).andExpect(status().isForbidden());
        }
        send(get("/api/leave-requests")).andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].employeeId").value(AISHA));
        // Three for everywhere, and the UAE's own.
        send(get("/api/holidays")).andExpect(jsonPath("$", hasSize(27))).andExpect(jsonPath("$[?(@.country != '' && @.country != 'UAE')]", hasSize(0)));
    }

    @Test
    void employeesCannotDoHrWork() throws Exception {
        becomeAisha();
        send(put("/api/employees/9"), AISHA_DETAILS.formatted(AISHA_EMAIL)).andExpect(status().isForbidden());
        send(post("/api/employees"), AISHA_DETAILS.formatted("new@example.com")).andExpect(status().isForbidden());
        send(delete("/api/employees/4")).andExpect(status().isForbidden());
        send(put("/api/leave-requests/1/status"), "{\"status\":\"approved\"}").andExpect(status().isForbidden());
        send(delete("/api/holidays/3")).andExpect(status().isForbidden());
        send(post("/api/holidays"), "{}").andExpect(status().isForbidden());
        send(get("/api/employees/9/login")).andExpect(status().isForbidden());
        send(post("/api/employees/9/login"), "{\"role\":\"HR\"}").andExpect(status().isForbidden());
    }

    @Test
    void employeesManageOnlyTheirOwnPendingLeave() throws Exception {
        becomeAisha();
        rejected(leave(4, "Sick leave", "2027-02-01", "2027-02-02"), "employeeId", "your own leave");
        send(delete("/api/leave-requests/1")).andExpect(status().isNotFound());
        leave(AISHA, "Sick leave", "2027-02-01", "2027-02-02").andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("pending"));
        String own = send(get("/api/leave-requests")).andReturn().getResponse().getContentAsString().replaceAll("^\\[\\{\"id\":(\\d+).*", "$1");
        Cookie aisha = session;
        session = signIn(HR_EMAIL, PASSWORD);
        send(put("/api/leave-requests/" + own + "/status"), "{\"status\":\"approved\"}").andExpect(status().isOk());
        session = aisha;
        rejected(send(delete("/api/leave-requests/" + own)), "status", "already decided");
        leave(AISHA, "Sick leave", "2027-03-01", "2027-03-02").andExpect(status().isCreated());
        String next = send(get("/api/leave-requests")).andReturn().getResponse().getContentAsString().replaceAll(".*\\{\"id\":(\\d+).*", "$1");
        send(delete("/api/leave-requests/" + next)).andExpect(status().isNoContent());
    }

    @Test
    void temporaryPasswordOnlyOpensThePasswordPage() throws Exception {
        String temporary = createLogin(AISHA, "HR");
        session = signIn(AISHA_EMAIL, temporary);
        send(get("/api/employees")).andExpect(status().isForbidden());
        rejected(send(put("/api/session/password"), "{\"current\":\"wrong\",\"next\":\"long-enough-1\"}"), "current", "current password");
        rejected(send(put("/api/session/password"), "{\"current\":\"%s\",\"next\":\"short\"}".formatted(temporary)), "next", "at least 10");
        rejected(send(put("/api/session/password"), "{\"current\":\"%1$s\",\"next\":\"%1$s\"}".formatted(temporary)), "next", "just used");
        choosePassword(temporary);
        send(get("/api/employees")).andExpect(jsonPath("$.items", hasSize(47)));
        trySignIn(AISHA_EMAIL, temporary).andExpect(status().isBadRequest());
    }

    @Test
    void newPasswordOrRemovedLoginEndsOpenSessions() throws Exception {
        Cookie hr = session;
        becomeAisha();
        Cookie aisha = session;
        session = hr;
        createLogin(AISHA, "EMPLOYEE");
        mvc.perform(get("/api/employees").cookie(aisha)).andExpect(status().isUnauthorized());
        aisha = signIn(AISHA_EMAIL, createLogin(AISHA, "EMPLOYEE"));
        send(delete("/api/employees/9/login")).andExpect(status().isNoContent());
        mvc.perform(get("/api/session").cookie(aisha)).andExpect(jsonPath("$.account").doesNotExist());
        send(get("/api/employees/9/login")).andExpect(jsonPath("$.role").doesNotExist());
    }

    @Test
    void hrCannotLockThemselvesOut() throws Exception {
        String temporary = createLogin(AISHA, "HR");
        session = signIn(AISHA_EMAIL, temporary);
        choosePassword(temporary);
        rejected(send(delete("/api/employees/9/login")), "role", "own login");
        rejected(send(post("/api/employees/9/login"), "{\"role\":\"EMPLOYEE\"}"), "role", "own login");
        rejected(send(delete("/api/employees/9")), "id", "remove yourself");
    }

    private void setLastDay(LocalDate day) throws Exception {
        String leaving = AISHA_DETAILS.formatted(AISHA_EMAIL).replace("\"Active\"", "\"Offboarding\",\"lastDay\":\"" + day + "\"");
        send(put("/api/employees/9"), leaving).andExpect(status().isOk());
    }

    @Test
    void loginEndsAfterTheLastWorkingDay() throws Exception {
        Cookie hr = session;
        becomeAisha();
        Cookie aisha = session;
        session = hr;

        setLastDay(LocalDate.now());
        mvc.perform(get("/api/employees").cookie(aisha)).andExpect(status().isOk());
        trySignIn(AISHA_EMAIL, PASSWORD).andExpect(status().isOk());

        setLastDay(LocalDate.now().minusDays(1));
        mvc.perform(get("/api/employees").cookie(aisha)).andExpect(status().isUnauthorized());
        rejected(trySignIn(AISHA_EMAIL, PASSWORD), "email", "after your last working day");
        rejected(trySignIn(AISHA_EMAIL, "wrong"), "password", "don’t match");
        send(get("/api/employees/9/login")).andExpect(jsonPath("$.ended").value(true)).andExpect(jsonPath("$.role").value("EMPLOYEE"));
        rejected(send(post("/api/employees/9/login"), "{\"role\":\"HR\"}"), "role", "has passed");
        send(get("/api/employees")).andExpect(jsonPath("$.items", hasSize(47)));

        send(put("/api/employees/9"), AISHA_DETAILS.formatted(AISHA_EMAIL)).andExpect(status().isOk());
        trySignIn(AISHA_EMAIL, PASSWORD).andExpect(status().isOk());
    }

    @Test
    void wrongPasswordsLockTheAccountForAWhile() throws Exception {
        trySignIn("nobody@example.com", "wrong").andExpect(status().isBadRequest());
        for (int i = 0; i < 5; i++) rejected(trySignIn(HR_EMAIL, "wrong"), "password", "don’t match");
        rejected(trySignIn(HR_EMAIL, PASSWORD), "password", "don’t match");
    }

    @Test
    void loginFollowsTheEmployeesEmail() throws Exception {
        String temporary = createLogin(AISHA, "EMPLOYEE");
        rejected(send(put("/api/employees/9"), AISHA_DETAILS.formatted(HR_EMAIL)), "email", "signs in with this email");
        send(put("/api/employees/9"), AISHA_DETAILS.formatted("Aisha@example.com")).andExpect(status().isOk());
        trySignIn(AISHA_EMAIL, temporary).andExpect(status().isBadRequest());
        trySignIn(" AISHA@example.com", temporary).andExpect(status().isOk());
    }
}
