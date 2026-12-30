package com.employeehrm.security;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestLimitsTest {
    @Test
    void countsEachPersonAndStartsAgainEveryMinute() {
        RequestLimits limits = new RequestLimits(2, 2, 2);
        assertThat(limits.allows("a", 2, 60_000)).isTrue();
        assertThat(limits.allows("a", 2, 61_000)).isTrue();
        assertThat(limits.allows("a", 2, 62_000)).isFalse();
        assertThat(limits.allows("b", 2, 62_000)).isTrue();
        assertThat(limits.allows("a", 2, 120_000)).isTrue();
    }

    @Test
    void signInsHaveTheirOwnLimit() throws Exception {
        RequestLimits limits = new RequestLimits(0, 1000, 1000);
        MockHttpServletResponse refused = send(limits, "POST");
        assertThat(refused.getStatus()).isEqualTo(429);
        assertThat(refused.getHeader("Retry-After")).isEqualTo("60");
        assertThat(send(limits, "GET").getStatus()).isEqualTo(HttpServletResponse.SC_OK);
    }

    private static MockHttpServletResponse send(RequestLimits limits, String method) throws Exception {
        var response = new MockHttpServletResponse();
        limits.doFilterInternal(new MockHttpServletRequest(method, "/api/session"), response, new MockFilterChain());
        return response;
    }
}
