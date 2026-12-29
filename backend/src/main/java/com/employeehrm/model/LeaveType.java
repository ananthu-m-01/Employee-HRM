package com.employeehrm.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A kind of leave and the most one person can take in a year. */
@Entity
@Table(name = "leaves")
public class LeaveType {
    public static final String COMP_OFF = "Comp off";
    /** Has no yearly limit, so it isn't in the table. */
    public static final String UNPAID = "Unpaid leave";

    @Id
    private Integer id;
    private String name;
    private int days;
    private String forGender;
    private boolean calendarDays;

    protected LeaveType() {}

    public String getName() {
        return name;
    }

    public int getDays() {
        return days;
    }

    public String getForGender() {
        return forGender;
    }

    /** Whether weekends and holidays count too. */
    public boolean isCalendarDays() {
        return calendarDays;
    }

    public boolean isFor(String gender) {
        return forGender == null || forGender.equals(gender);
    }

    public boolean isCompOff() {
        return COMP_OFF.equals(name);
    }
}
