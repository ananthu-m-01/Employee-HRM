package com.employeehrm.security;

import com.employeehrm.repository.AccountRepository;
import com.employeehrm.service.LastDay;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.context.NullSecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.session.web.http.CookieSerializer;
import org.springframework.session.web.http.DefaultCookieSerializer;

@Configuration
class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    }

    /** Scripts can't read it, other sites can't send it, and over HTTPS it is never sent any other way. */
    @Bean
    CookieSerializer sessionCookie() {
        var cookie = new DefaultCookieSerializer();
        cookie.setCookieName("HRM_SESSION");
        cookie.setCookiePath("/");
        cookie.setSameSite("Strict");
        cookie.setUseHttpOnlyCookie(true);
        cookie.setUseBase64Encoding(false); // decoding someone's outdated cookie could give text PostgreSQL refuses
        return cookie;
    }

    /** Anything not listed for employees is for HR only. */
    @Bean
    SecurityFilterChain security(
            HttpSecurity http, AccountRepository accounts, LastDay lastDay,
            @Value("${hrm.limits.sign-ins}") int signIns, @Value("${hrm.limits.requests}") int requestsAMinute, @Value("${hrm.limits.questions}") int questions) throws Exception {
        // Browsers share cookies between ports on localhost, so this name must not clash with other projects.
        var csrfTokens = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrfTokens.setCookieName("HRM_CSRF");
        return http
                .authorizeHttpRequests(requests -> requests
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/api/session").permitAll()
                        .requestMatchers("/actuator/health/**").permitAll()
                        .requestMatchers("/api/session/password").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/employees", "/api/leave-requests", "/api/leaves", "/api/holidays", "/api/attendance/today").hasAnyRole(Roles.HR, Roles.EMPLOYEE)
                        .requestMatchers(HttpMethod.POST, "/api/leave-requests", "/api/attendance/check-in", "/api/attendance/check-out").hasAnyRole(Roles.HR, Roles.EMPLOYEE)
                        .requestMatchers(HttpMethod.DELETE, "/api/leave-requests/*").hasAnyRole(Roles.HR, Roles.EMPLOYEE)
                        // Holidays change everyone's leave, and the HR team covers every country.
                        .requestMatchers("/api/holidays/**", "/api/hr-team/**").hasRole(Roles.GLOBAL_HR)
                        .requestMatchers("/api/**").hasRole(Roles.HR)
                        .anyRequest().denyAll())
                .addFilterBefore(new SessionFilter(accounts, lastDay), AnonymousAuthenticationFilter.class)
                .addFilterAfter(new RequestLimits(signIns, requestsAMinute, questions), AnonymousAuthenticationFilter.class)
                .securityContext(context -> context.securityContextRepository(new NullSecurityContextRepository()))
                .csrf(csrf -> csrf.spa().csrfTokenRepository(csrfTokens))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, exception) -> refuse(response, 401, "Sign in to continue."))
                        .accessDeniedHandler((request, response, exception) -> refuse(response, 403, "You don’t have access to this.")))
                .requestCache(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .build();
    }

    static void refuse(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"message\":\"" + message + "\",\"errors\":{}}");
    }
}
