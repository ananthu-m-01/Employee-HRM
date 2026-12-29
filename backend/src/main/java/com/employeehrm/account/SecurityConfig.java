package com.employeehrm.account;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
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

@Configuration
class SecurityConfig {
    static final String HR = "HR";
    static final String EMPLOYEE = "EMPLOYEE";

    @Bean
    PasswordEncoder passwordEncoder() {
        return Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    }

    /** Anything not listed for employees is for HR only. */
    @Bean
    SecurityFilterChain security(HttpSecurity http, AccountRepository accounts) throws Exception {
        // Browsers share cookies between ports on localhost, so this name must not clash with other projects.
        var csrfTokens = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrfTokens.setCookieName("HRM_CSRF");
        return http
                .authorizeHttpRequests(requests -> requests
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/api/session").permitAll()
                        .requestMatchers("/api/session/password").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/employees", "/api/leave-requests", "/api/holidays").hasAnyRole(HR, EMPLOYEE)
                        .requestMatchers(HttpMethod.POST, "/api/leave-requests").hasAnyRole(HR, EMPLOYEE)
                        .requestMatchers(HttpMethod.DELETE, "/api/leave-requests/*").hasAnyRole(HR, EMPLOYEE)
                        .requestMatchers("/api/**").hasRole(HR)
                        .anyRequest().denyAll())
                .addFilterBefore(new SessionFilter(accounts), AnonymousAuthenticationFilter.class)
                .securityContext(context -> context.securityContextRepository(new NullSecurityContextRepository()))
                .csrf(csrf -> csrf.spa().csrfTokenRepository(csrfTokens))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, exception) -> refuse(response, 401, "Sign in to continue."))
                        .accessDeniedHandler((request, response, exception) -> refuse(response, 403, "You don’t have access to this.")))
                .requestCache(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .build();
    }

    private static void refuse(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"message\":\"" + message + "\",\"errors\":{}}");
    }
}
