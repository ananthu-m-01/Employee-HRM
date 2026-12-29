package com.employeehrm.account;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "accounts")
public class Account {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    Long employeeId;
    String name;
    String email;
    String passwordHash;
    String role;
    boolean temporaryPassword;
    /** Goes up with every new password, which signs out everyone using the old one. */
    int passwordVersion;
    int failedSignIns;
    Instant lockedUntil;

    protected Account() {}

    Account(Long employeeId, String name, String email) {
        this.employeeId = employeeId;
        describe(name, email);
    }

    /** Kept the same as the employee record. */
    public final void describe(String name, String email) {
        this.name = name;
        this.email = email;
    }

    void setPassword(String hash, boolean temporary) {
        passwordHash = hash;
        temporaryPassword = temporary;
        passwordVersion++;
        failedSignIns = 0;
        lockedUntil = null;
    }

    public Long getEmployeeId() {
        return employeeId;
    }
}
