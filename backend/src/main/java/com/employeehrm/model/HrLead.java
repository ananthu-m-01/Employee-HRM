package com.employeehrm.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

/** Someone in the HR team. `country` and `managerId` are null only for the global head. */
@Entity
@Table(name = "hr_team")
public class HrLead {
    @Id
    private Long id;
    private String name;
    private String email;
    private String title;
    private String country;
    private String city;
    private LocalDate startDate;
    private Long managerId;
    private String gender;
    private Long employeeId;

    protected HrLead() {}

    /** Kept the same as their employee record. */
    public void describe(String name, String email) {
        this.name = name;
        this.email = email;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getTitle() {
        return title;
    }

    public String getCountry() {
        return country;
    }

    public String getGender() {
        return gender;
    }

    public String getCity() {
        return city;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public Long getManagerId() {
        return managerId;
    }
}
