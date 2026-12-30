package com.employeehrm.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Turns away anyone asking far too often, and bodies far bigger than any form, before they cost anything. */
class RequestLimits extends OncePerRequestFilter {
    private static final int LARGEST_BODY = 64 * 1024;
    private final int signIns;
    private final int requests;
    private final int questions;
    private volatile Minute minute = new Minute(0, new ConcurrentHashMap<>());

    private record Minute(long number, ConcurrentHashMap<String, Integer> counts) {}

    RequestLimits(int signIns, int requests, int questions) {
        this.signIns = signIns;
        this.requests = requests;
        this.questions = questions;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        if (request.getContentLengthLong() > LARGEST_BODY || request.getHeader("Transfer-Encoding") != null) {
            SecurityConfig.refuse(response, 413, "That’s too much to send at once.");
            return;
        }
        // Checking a password is slow on purpose, so sign-ins get a much lower limit.
        boolean signingIn = "POST".equals(request.getMethod()) && "/api/session".equals(request.getRequestURI());
        // Every question to Claude costs money.
        boolean asking = "POST".equals(request.getMethod()) && "/api/questions".equals(request.getRequestURI());
        String who = signingIn ? "sign-in " + request.getRemoteAddr() : asking ? "question " + who(request) : who(request);
        if (!allows(who, signingIn ? signIns : asking ? questions : requests, System.currentTimeMillis())) {
            response.setHeader("Retry-After", "60");
            SecurityConfig.refuse(response, 429, "Too many requests. Wait a minute, then try again.");
            return;
        }
        chain.doFilter(request, response);
    }

    /** Counts start again every minute, which also keeps the list short. */
    boolean allows(String who, int limit, long now) {
        Minute current = minute;
        if (current.number != now / 60_000) minute = current = new Minute(now / 60_000, new ConcurrentHashMap<>());
        return current.counts.merge(who, 1, Integer::sum) <= limit;
    }

    private static String who(HttpServletRequest request) {
        var login = SecurityContextHolder.getContext().getAuthentication();
        return login != null && login.getPrincipal() instanceof SignedIn signedIn ? "account " + signedIn.accountId() : "address " + request.getRemoteAddr();
    }
}
