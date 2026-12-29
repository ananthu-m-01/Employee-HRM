package com.employeehrm.repository;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class AuditLogRepository {
    private final JdbcClient jdbc;

    AuditLogRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** `accountId` is null when nobody is signed in. */
    public void add(Long accountId, String address, String method, String path, int status) {
        jdbc.sql("insert into audit_log (account_id, address, method, path, status) values (?, ?, ?, ?, ?)")
                .params(accountId, address, method, path.substring(0, Math.min(300, path.length())), status).update();
    }
}
