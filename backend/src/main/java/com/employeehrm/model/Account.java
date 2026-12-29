package com.employeehrm.model;

import com.employeehrm.dto.AccountDto;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;

@Entity
@Table(name = "accounts")
public class Account {
    private static final int TRIES = 5;
    private static final Duration LOCK = Duration.ofMinutes(15);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long employeeId;
    private String name;
    private String email;
    private String passwordHash;
    private String role;
    private boolean temporaryPassword;
    /** Goes up with every new password, which signs out everyone using the old one. */
    private int passwordVersion;
    private int failedSignIns;
    private Instant lockedUntil;
    /** Set for the logins of the HR team. */
    @ManyToOne
    @JoinColumn(name = "hr_lead_id")
    private HrLead lead;

    protected Account() {}

    public Account(Long employeeId, String name, String email) {
        this.employeeId = employeeId;
        describe(name, email);
    }

    public Account(HrLead lead) {
        this.lead = lead;
        employeeId = lead.getEmployeeId();
        role = "HR";
        describe(lead.getName(), lead.getEmail());
    }

    /** Kept the same as the employee record. */
    public final void describe(String name, String email) {
        this.name = name;
        this.email = email;
    }

    public void setPassword(String hash, boolean temporary) {
        passwordHash = hash;
        temporaryPassword = temporary;
        passwordVersion++;
        failedSignIns = 0;
        lockedUntil = null;
    }

    /** Notes a try at the password, and says whether to let them in. Five wrong ones lock the account for a while. */
    public boolean allowTry(boolean matches) {
        if (lockedUntil != null && lockedUntil.isAfter(Instant.now())) return false;
        lockedUntil = null;
        failedSignIns = matches ? 0 : failedSignIns + 1;
        if (failedSignIns >= TRIES) {
            failedSignIns = 0;
            lockedUntil = Instant.now().plus(LOCK);
        }
        return matches;
    }

    /** `lead` is their place in the HR team, which sets the country they reach. */
    public void setRole(String role, HrLead lead) {
        this.role = role;
        this.lead = lead;
    }

    public AccountDto toDto() {
        return new AccountDto(id, employeeId, name, email, role, temporaryPassword, getCountry());
    }

    /** Known for the HR team. An employee's is on their own record. */
    public String getGender() {
        return lead == null ? null : lead.getGender();
    }

    /** The only country an HR login reaches, or null for no limit. */
    public String getCountry() {
        return lead == null ? null : lead.getCountry();
    }

    public Long getId() {
        return id;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getRole() {
        return role;
    }

    public boolean isTemporaryPassword() {
        return temporaryPassword;
    }

    public int getPasswordVersion() {
        return passwordVersion;
    }
}
