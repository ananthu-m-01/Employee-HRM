package com.employeehrm.service.ask;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.employeehrm.exception.UnavailableException;
import com.employeehrm.service.ask.QuestionPlan.Operator;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Talks to a stand-in on this computer, never to Claude, so it costs nothing. */
class ClaudeReaderTest {
    private static final String PLAN = """
            {"problem":"","understood":"People in India.","answer":"LIST","measure":null,"groupBy":null,"conditions":[{"field":"ANNUAL_LEAVE_LEFT","operator":"MORE_THAN","values":["10"]}],\
            "columns":["DEPARTMENT"],"sortBy":"ANNUAL_LEAVE_LEFT","descending":true,"limit":0,"periodFrom":"","periodTo":"","includeLeavers":false}""";
    private HttpServer server;
    private int status = 200;
    private String stop = "end_turn";
    private String text = PLAN;
    private String sent;
    private String betas;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            sent = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            betas = String.join(",", exchange.getRequestHeaders().getOrDefault("anthropic-beta", List.of()));
            String quoted = "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
            byte[] body = (status == 200
                    ? "{\"id\":\"msg_1\",\"type\":\"message\",\"role\":\"assistant\",\"model\":\"claude-opus-5-6\",\"content\":[{\"type\":\"text\",\"text\":" + quoted + "}],\"stop_reason\":\"" + stop
                            + "\",\"stop_sequence\":null,\"usage\":{\"input_tokens\":1,\"output_tokens\":1}}"
                    : "{\"type\":\"error\",\"error\":{\"type\":\"some_error\",\"message\":\"no\"}}").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("content-type", "application/json");
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private QuestionPlan read() {
        return new ClaudeReader("test-key", "http://127.0.0.1:" + server.getAddress().getPort())
                .read("Who has more than 10 leave days left?", LocalDate.of(2026, 12, 30), List.of("India", "UAE"), List.of("Design"));
    }

    private String failure() {
        return assertThrows(UnavailableException.class, this::read).getMessage();
    }

    @Test
    void sendsTheQuestionAndReadsThePlan() {
        QuestionPlan plan = read();
        assertEquals(Field.ANNUAL_LEAVE_LEFT, plan.conditions().getFirst().field());
        assertEquals(Operator.MORE_THAN, plan.conditions().getFirst().operator());
        assertEquals(Field.ANNUAL_LEAVE_LEFT, plan.sortBy().orElseThrow());
        assertTrue(plan.groupBy().isEmpty());
        assertTrue(sent.contains("\"model\":\"claude-opus-5-6\""), sent);
        assertTrue(sent.contains("Who has more than 10 leave days left?") && sent.contains("India; UAE") && sent.contains("2026-12-30, a wednesday"), sent);
        assertTrue(sent.contains("\"json_schema\"") && sent.contains("ANNUAL_LEAVE_LEFT") && sent.contains("\"effort\":\"medium\""), sent);
        assertTrue(sent.contains("\"fallbacks\":\"default\"") && betas.contains("server-side-fallback-2026-07-01"), sent + betas);
        assertFalse(sent.contains("\"nullable\""), sent); // Claude refuses that keyword
    }

    @Test
    void explainsWhatWentWrong() {
        stop = "refusal";
        assertTrue(failure().contains("declined"));
        stop = "schema_enforcement_failed";
        assertTrue(failure().contains("didn’t finish"));
        stop = "end_turn";
        text = "not a plan";
        assertTrue(failure().contains("couldn’t read"));
        status = 401;
        assertTrue(failure().contains("aren’t set up"));
        status = 400;
        assertTrue(failure().contains("credit"));
        server.stop(0);
        assertTrue(failure().contains("Can’t reach"));
    }
}
