package com.employeehrm.account;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.Serializable;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Looks the account up on every request, so a removed login, a new role or a new
 * password takes effect at once instead of when the session ends.
 */
class SessionFilter extends OncePerRequestFilter {
    private static final String KEY = "login";
    private final AccountRepository accounts;

    private record Login(Long accountId, int passwordVersion) implements Serializable {}

    SessionFilter(AccountRepository accounts) {
        this.accounts = accounts;
    }

    /** Always a new session, so an id from before signing in is worthless. */
    static void start(HttpServletRequest request, Account account) {
        end(request);
        request.getSession().setAttribute(KEY, new Login(account.id, account.passwordVersion));
    }

    static void end(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(KEY) instanceof Login login) {
            accounts.findById(login.accountId()).filter(account -> account.passwordVersion == login.passwordVersion()).ifPresent(account -> {
                // Until a temporary password is replaced, all it opens is the page that replaces it.
                String role = account.temporaryPassword ? "ROLE_TEMPORARY" : "ROLE_" + account.role;
                var signedIn = new SignedIn(account.id, account.employeeId, SecurityConfig.HR.equals(account.role));
                var context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(signedIn, null, List.of(new SimpleGrantedAuthority(role))));
                SecurityContextHolder.setContext(context);
            });
        }
        chain.doFilter(request, response);
    }
}
