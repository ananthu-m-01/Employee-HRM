package com.employeehrm.service;

import com.employeehrm.repository.HolidayRepository;
import com.employeehrm.repository.LeaveRepository;
import com.employeehrm.repository.LeaveTypeRepository;
import org.springframework.stereotype.Component;

@Component
public class LeaveBooks {
    private final LeaveRepository requests;
    private final HolidayRepository holidays;
    private final LeaveTypeRepository types;

    LeaveBooks(LeaveRepository requests, HolidayRepository holidays, LeaveTypeRepository types) {
        this.requests = requests;
        this.holidays = holidays;
        this.types = types;
    }

    /** `all()` in the book only lists this country, or everyone when it is empty. */
    public LeaveBook open(String country) {
        return new LeaveBook(requests.findViews(null, country), requests.findAll(), holidays.findAll(), types.findAll());
    }
}
