package com.employeehrm.model;

import com.employeehrm.dto.HolidayDto;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "holidays")
public class Holiday {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    @Column(name = "holiday_date")
    private LocalDate date;
    private boolean yearly;
    private String country;

    protected Holiday() {}

    public Holiday(HolidayDto data) {
        apply(data);
    }

    public void apply(HolidayDto data) {
        name = data.name().trim();
        date = data.date();
        yearly = data.yearly();
        country = data.country();
    }

    public HolidayDto toDto() {
        return new HolidayDto(id, name, date, yearly, country);
    }

    public boolean appliesIn(String where) {
        return country.isEmpty() || country.equals(where);
    }

    /** A yearly 29 February falls on the 28th in a common year, which is what withYear does. */
    public boolean fallsOn(LocalDate day) {
        return (yearly ? date.withYear(day.getYear()) : date).equals(day);
    }
}
