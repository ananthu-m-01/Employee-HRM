package com.employeehrm.config;

import com.employeehrm.model.Account;
import com.employeehrm.repository.AccountRepository;
import com.employeehrm.repository.HrTeamRepository;
import com.employeehrm.service.TemporaryPassword;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gives everyone in hr_team who has no login one, and adds their temporary passwords to a private file.
 * Only runs when started with --hrm.hr-logins-file=<file>.
 */
@Component
@ConditionalOnProperty("hrm.hr-logins-file")
public class HrTeamLogins implements ApplicationRunner {
    private static final Logger LOG = LoggerFactory.getLogger(HrTeamLogins.class);
    private final HrTeamRepository team;
    private final AccountRepository accounts;
    private final PasswordEncoder passwords;
    private final Path file;

    public HrTeamLogins(HrTeamRepository team, AccountRepository accounts, PasswordEncoder passwords, @Value("${hrm.hr-logins-file}") String file) {
        this.team = team;
        this.accounts = accounts;
        this.passwords = passwords;
        this.file = Path.of(file); // Spring's own conversion refuses paths that start with ../
    }

    /** All or nothing: if the file can't be written, no login is kept. */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void run(ApplicationArguments args) throws IOException {
        StringBuilder lines = new StringBuilder();
        int made = 0;
        for (var lead : team.findAll()) {
            if (accounts.findByEmail(lead.getEmail()).isPresent()) continue;
            String password = TemporaryPassword.next();
            Account account = new Account(lead);
            account.setPassword(passwords.encode(password), true);
            accounts.save(account);
            lines.append(String.join(",", lead.getName(), lead.getCountry() == null ? "All countries" : lead.getCountry(), lead.getEmail(), password)).append("\r\n");
            made++;
        }
        accounts.flush();
        if (made > 0) {
            if (!Files.exists(file)) lines.insert(0, "\uFEFFName,Country,Email,Temporary password\r\n");
            Files.createDirectories(file.toAbsolutePath().getParent());
            Files.writeString(file, lines, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        }
        LOG.info("Created {} HR team logins", made);
    }
}
