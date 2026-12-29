package com.employeehrm.config;

import com.employeehrm.model.Account;
import com.employeehrm.repository.AccountRepository;
import com.employeehrm.security.Roles;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates the first HR login from local.properties while there isn't one. */
@Component
class FirstHr implements ApplicationRunner {
    private static final Logger LOG = LoggerFactory.getLogger(FirstHr.class);
    private final AccountRepository accounts;
    private final PasswordEncoder passwords;
    private final String name;
    private final String email;
    private final String password;

    FirstHr(AccountRepository accounts, PasswordEncoder passwords, @Value("${hrm.first-hr.name:HR}") String name, @Value("${hrm.first-hr.email:}") String email, @Value("${hrm.first-hr.password:}") String password) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.name = name;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (accounts.existsByRole(Roles.HR)) return;
        if (email.isBlank() || password.isBlank()) {
            LOG.warn("Nobody can sign in yet. Set hrm.first-hr.email and hrm.first-hr.password in local.properties, then restart.");
            return;
        }
        Account account = new Account(null, name.trim(), email.trim().toLowerCase(Locale.ROOT));
        account.setRole(Roles.HR, null);
        account.setPassword(passwords.encode(password), true);
        accounts.save(account);
    }
}
