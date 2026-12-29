package com.employeehrm;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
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
abstract class ApiTestBase {
    static final String HR_EMAIL = "hr@test.example";
    static final String PASSWORD = "a-new-password";
    static final int AISHA = 9;

    @Autowired
    MockMvc mvc;

    /** Whoever the requests come from. Starts as HR. */
    Cookie session;

    @BeforeEach
    void signInAsHr() throws Exception {
        session = signIn(HR_EMAIL, "first-password");
        choosePassword("first-password");
    }

    Cookie signIn(String email, String password) throws Exception {
        return trySignIn(email, password).andExpect(status().isOk()).andReturn().getResponse().getCookie("HRM_SESSION");
    }

    ResultActions trySignIn(String email, String password) throws Exception {
        return mvc.perform(post("/api/session").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"%s","password":"%s"}""".formatted(email, password)));
    }

    void choosePassword(String current) throws Exception {
        session = send(put("/api/session/password"), """
                {"current":"%s","next":"%s"}""".formatted(current, PASSWORD)).andExpect(status().isOk()).andReturn().getResponse().getCookie("HRM_SESSION");
    }

    /** HR gives the employee a login. Returns the temporary password. */
    String createLogin(int employee, String role) throws Exception {
        String body = send(post("/api/employees/" + employee + "/login"), "{\"role\":\"" + role + "\"}").andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.password");
    }

    ResultActions send(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.cookie(session).with(csrf()));
    }

    ResultActions send(MockHttpServletRequestBuilder request, String json) throws Exception {
        return send(request.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    ResultActions leave(int employee, String kind, String from, String to) throws Exception {
        return send(post("/api/leave-requests"), """
                {"employeeId":%d,"kind":"%s","from":"%s","to":"%s","status":"approved"}""".formatted(employee, kind, from, to));
    }

    void rejected(ResultActions result, String field, String message) throws Exception {
        result.andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors." + field, containsString(message)));
    }
}
