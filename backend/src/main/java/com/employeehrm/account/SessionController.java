package com.employeehrm.account;

import com.employeehrm.common.InvalidRequestException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Signing in and out. A refused password must still be counted, so those errors don't roll back. */
@RestController
@RequestMapping("/api/session")
@Transactional(noRollbackFor = InvalidRequestException.class)
class SessionController {
    private static final int TRIES = 5;
    private static final Duration LOCK = Duration.ofMinutes(15);

    private final AccountRepository accounts;
    private final PasswordEncoder passwords;
    private final String unknownAccountHash;

    record AccountDto(Long id, Long employeeId, String name, String email, String role, boolean temporaryPassword) {}

    /** `account` is left out when nobody is signed in. */
    record SessionDto(AccountDto account) {}

    record SignIn(
            @NotBlank(message = "Enter your work email.") @Size(max = 200, message = "Use 200 characters or fewer.") String email,
            @NotBlank(message = "Enter your password.") @Size(max = 200, message = "Use 200 characters or fewer.") String password) {}

    record NewPassword(
            @NotBlank(message = "Enter your current password.") @Size(max = 200, message = "Use 200 characters or fewer.") String current,
            @NotBlank(message = "Enter a new password.") @Size(min = 10, max = 200, message = "Use at least 10 characters.") String next) {}

    SessionController(AccountRepository accounts, PasswordEncoder passwords) {
        this.accounts = accounts;
        this.passwords = passwords;
        unknownAccountHash = passwords.encode("nobody");
    }

    @GetMapping
    SessionDto current(@AuthenticationPrincipal SignedIn signedIn) {
        return new SessionDto(signedIn == null ? null : accounts.findById(signedIn.accountId()).map(SessionController::toDto).orElse(null));
    }

    @PostMapping
    SessionDto signIn(@Valid @RequestBody SignIn data, HttpServletRequest request) {
        Account account = accounts.findForSignIn(data.email().trim().toLowerCase(Locale.ROOT)).orElse(null);
        // Same work and same answer either way, so nobody can find out who has an account.
        if (account == null) passwords.matches(data.password(), unknownAccountHash);
        if (account == null || !isRight(account, data.password())) throw new InvalidRequestException("password", "That email and password don’t match. After 5 wrong tries, wait 15 minutes.");
        SessionFilter.start(request, account);
        return new SessionDto(toDto(account));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void signOut(HttpServletRequest request) {
        SessionFilter.end(request);
    }

    @PutMapping("/password")
    SessionDto changePassword(@Valid @RequestBody NewPassword data, @AuthenticationPrincipal SignedIn signedIn, HttpServletRequest request) {
        String email = accounts.findById(signedIn.accountId()).orElseThrow().email;
        Account account = accounts.findForSignIn(email).orElseThrow();
        if (!isRight(account, data.current())) throw new InvalidRequestException("current", "That isn’t your current password.");
        if (data.next().equals(data.current())) throw new InvalidRequestException("next", "Choose a password you haven’t just used.");
        account.setPassword(passwords.encode(data.next()), false);
        SessionFilter.start(request, account);
        return new SessionDto(toDto(account));
    }

    private boolean isRight(Account account, String password) {
        boolean matches = passwords.matches(password, account.passwordHash);
        if (account.lockedUntil != null && account.lockedUntil.isAfter(Instant.now())) return false;
        account.lockedUntil = null;
        account.failedSignIns = matches ? 0 : account.failedSignIns + 1;
        if (account.failedSignIns >= TRIES) {
            account.failedSignIns = 0;
            account.lockedUntil = Instant.now().plus(LOCK);
        }
        return matches;
    }

    private static AccountDto toDto(Account account) {
        return new AccountDto(account.id, account.employeeId, account.name, account.email, account.role, account.temporaryPassword);
    }
}
