package com.employeehrm.controller;

import com.employeehrm.dto.NewPasswordDto;
import com.employeehrm.dto.SessionDto;
import com.employeehrm.dto.SignInDto;
import com.employeehrm.model.Account;
import com.employeehrm.security.SessionFilter;
import com.employeehrm.security.SignedIn;
import com.employeehrm.service.SessionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Signing in and out. */
@RestController
@RequestMapping("/api/session")
class SessionController {
    private final SessionService sessions;

    SessionController(SessionService sessions) {
        this.sessions = sessions;
    }

    @GetMapping
    SessionDto current(@AuthenticationPrincipal SignedIn signedIn) {
        return new SessionDto(sessions.current(signedIn).map(Account::toDto).orElse(null));
    }

    @PostMapping
    SessionDto signIn(@Valid @RequestBody SignInDto data, HttpServletRequest request) {
        return start(sessions.signIn(data), request);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void signOut(HttpServletRequest request) {
        SessionFilter.end(request);
    }

    @PutMapping("/password")
    SessionDto changePassword(@Valid @RequestBody NewPasswordDto data, @AuthenticationPrincipal SignedIn signedIn, HttpServletRequest request) {
        return start(sessions.changePassword(data, signedIn), request);
    }

    private static SessionDto start(Account account, HttpServletRequest request) {
        SessionFilter.start(request, account);
        return new SessionDto(account.toDto());
    }
}
