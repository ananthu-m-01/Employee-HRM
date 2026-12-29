package com.employeehrm.service;

import com.employeehrm.dto.NewPasswordDto;
import com.employeehrm.dto.SignInDto;
import com.employeehrm.exception.InvalidRequestException;
import com.employeehrm.model.Account;
import com.employeehrm.repository.AccountRepository;
import com.employeehrm.security.SignedIn;
import java.util.Locale;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Checks and changes passwords. A refused password must still be counted, so those errors don't roll back. */
@Service
@Transactional(noRollbackFor = InvalidRequestException.class)
public class SessionService {
    private final AccountRepository accounts;
    private final PasswordEncoder passwords;
    private final LastDay lastDay;
    private final String unknownAccountHash;

    SessionService(AccountRepository accounts, PasswordEncoder passwords, LastDay lastDay) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.lastDay = lastDay;
        unknownAccountHash = passwords.encode("nobody");
    }

    /** Empty when nobody is signed in. */
    public Optional<Account> current(SignedIn signedIn) {
        return signedIn == null ? Optional.empty() : accounts.findById(signedIn.accountId());
    }

    /** Who to sign in. Refuses anyone who shouldn't be. */
    public Account signIn(SignInDto data) {
        Account account = accounts.findForSignIn(data.email().trim().toLowerCase(Locale.ROOT)).orElse(null);
        // Same work and same answer either way, so nobody can find out who has an account.
        if (account == null) passwords.matches(data.password(), unknownAccountHash);
        if (account == null || !isRight(account, data.password())) throw new InvalidRequestException("password", "That email and password don’t match. After 5 wrong tries, wait 15 minutes.");
        // Only said to someone who knows the password.
        if (lastDay.hasPassed(account.getEmployeeId())) throw new InvalidRequestException("email", "This login ended after your last working day. Ask HR if you need something.");
        return account;
    }

    public Account changePassword(NewPasswordDto data, SignedIn signedIn) {
        String email = accounts.findById(signedIn.accountId()).orElseThrow().getEmail();
        Account account = accounts.findForSignIn(email).orElseThrow();
        if (!isRight(account, data.current())) throw new InvalidRequestException("current", "That isn’t your current password.");
        if (data.next().equals(data.current())) throw new InvalidRequestException("next", "Choose a password you haven’t just used.");
        account.setPassword(passwords.encode(data.next()), false);
        return account;
    }

    private boolean isRight(Account account, String password) {
        return account.allowTry(passwords.matches(password, account.getPasswordHash()));
    }
}
