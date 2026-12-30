package com.employeehrm.model;

import com.employeehrm.dto.EmployeeDto;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

@Entity
@Table(name = "employees")
public class Employee {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String email;
    private String title;
    private String department;
    @Column(name = "lead_name")
    private String lead;
    private String location;
    @Column(name = "contract_type")
    private String type;
    @Column(name = "working_format")
    private String format;
    private String status;
    @Column(name = "start_date")
    private LocalDate start;
    private LocalDate lastDay;
    private LocalDate birthday;
    private BigDecimal salary;
    private int leaveTaken;
    /** Decides between paternity and maternity leave. */
    private String gender;
    /** Worked out from the location by the database. */
    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    @Column(insertable = false, updatable = false)
    private String country;

    public static String cleanEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public void apply(EmployeeDto data) {
        name = data.name().trim();
        email = cleanEmail(data.email());
        title = data.title().trim();
        department = data.department();
        lead = data.lead();
        location = data.location().trim();
        type = data.type();
        format = data.format();
        status = data.status();
        start = data.start();
        // A last day only means something while someone is leaving.
        lastDay = "Offboarding".equals(status) ? data.lastDay() : null;
        birthday = data.birthday();
        salary = data.salary();
        leaveTaken = data.leaveTaken();
        gender = data.gender();
    }

    public EmployeeDto toDto() {
        return new EmployeeDto(id, name, email, title, department, lead, location, type, format, status, start, lastDay, birthday, salary, leaveTaken, gender);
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

    public LocalDate getStart() {
        return start;
    }

    public LocalDate getLastDay() {
        return lastDay;
    }

    public String getLocation() {
        return location;
    }

    public String getCountry() {
        return country;
    }

    public String getGender() {
        return gender;
    }

    public int getLeaveTaken() {
        return leaveTaken;
    }
}
