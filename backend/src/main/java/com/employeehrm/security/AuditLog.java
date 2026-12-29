package com.employeehrm.security;

import com.employeehrm.repository.AuditLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Notes every change and every exported file in audit_log. Never what was sent, which may be a password or someone's pay. */
@Component
class AuditLog implements HandlerInterceptor, WebMvcConfigurer {
    private final AuditLogRepository entries;

    AuditLog(AuditLogRepository entries) {
        this.entries = entries;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this).addPathPatterns("/api/**");
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception exception) {
        String path = request.getRequestURI();
        if ("GET".equals(request.getMethod()) && !path.endsWith("/file")) return;
        var login = SecurityContextHolder.getContext().getAuthentication();
        Long account = login != null && login.getPrincipal() instanceof SignedIn signedIn ? signedIn.accountId() : null;
        entries.add(account, request.getRemoteAddr(), request.getMethod(), path, response.getStatus());
    }
}
