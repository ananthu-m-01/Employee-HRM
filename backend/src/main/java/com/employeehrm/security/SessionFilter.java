package com.employeehrm.security;

import com.employeehrm.model.Account;
import com.employeehrm.repository.AccountRepository;
import com.employeehrm.service.LastDay;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Looks the account up on every request, so a removed login, a new role, a new
 * password or a last working day takes effect at once instead of when the session ends.
 */
public class SessionFilter extends OncePerRequestFilter {
    // Plain values, so sessions saved in the database survive changes to the code.
    private static final String ACCOUNT = "accountId";
    private static final String VERSION = "passwordVersion";

    private final AccountRepository accounts;
    private final LastDay lastDay;

    SessionFilter(AccountRepository accounts, LastDay lastDay) {
        this.accounts = accounts;
        this.lastDay = lastDay;
    }

    /** Always a new session, so an id from before signing in is worthless. */
    public static void start(HttpServletRequest request, Account account) {
        end(request);
        HttpSession session = request.getSession();
        session.setAttribute(ACCOUNT, account.getId());
        session.setAttribute(VERSION, account.getPasswordVersion());
    }

    public static void end(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(ACCOUNT) instanceof Long accountId && session.getAttribute(VERSION) instanceof Integer version) {
            accounts.findById(accountId).filter(account -> account.getPasswordVersion() == version && !lastDay.hasPassed(account.getEmployeeId())).ifPresent(account -> {
                // Until a temporary password is replaced, all it opens is the page that replaces it.
                List<SimpleGrantedAuthority> roles = new ArrayList<>();
                roles.add(new SimpleGrantedAuthority(account.isTemporaryPassword() ? "ROLE_TEMPORARY" : "ROLE_" + account.getRole()));
                var signedIn = new SignedIn(account.getId(), account.getEmployeeId(), Roles.HR.equals(account.getRole()), account.getCountry());
                if (!account.isTemporaryPassword() && signedIn.isHr() && !signedIn.isLimited()) roles.add(new SimpleGrantedAuthority("ROLE_" + Roles.GLOBAL_HR));
                var context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(signedIn, null, roles));
                SecurityContextHolder.setContext(context);
            });
        }
        chain.doFilter(request, response);
    }
}
