package com.employeehrm;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

/** Accounts come from the database, so Spring's own default user is left out. */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class EmployeeHrmApplication {
    public static void main(String[] args) {
        SpringApplication.run(EmployeeHrmApplication.class, args);
    }
}
