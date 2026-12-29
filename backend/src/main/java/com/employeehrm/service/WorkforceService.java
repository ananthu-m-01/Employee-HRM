package com.employeehrm.service;

import com.employeehrm.dto.WorkforceSummary;
import com.employeehrm.model.Employee;
import com.employeehrm.repository.EmployeeRepository;
import com.employeehrm.repository.WorkforceRepository;
import com.employeehrm.security.SignedIn;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Works out the dashboard’s headcount, joiners and leavers. */
@Service
@Transactional(readOnly = true)
public class WorkforceService {
    private static final int MONTHS = 12;

    private final WorkforceRepository workforce;
    private final EmployeeRepository employees;

    WorkforceService(WorkforceRepository workforce, EmployeeRepository employees) {
        this.workforce = workforce;
        this.employees = employees;
    }

    public WorkforceSummary summary(LocalDate today, SignedIn signedIn) {
        String country = signedIn.countryFilter();
        YearMonth first = YearMonth.from(today).minusMonths(MONTHS - 1);
        int headcount = workforce.headcount(today, country);
        List<Integer> joined = byMonth("start_date", first, today, country);
        List<Integer> resigned = byMonth("last_day", first, today.minusDays(1), country);
        // Working backwards: last month ended with today's people, less this month's joiners, plus its leavers.
        Integer[] atEnd = new Integer[MONTHS];
        atEnd[MONTHS - 1] = headcount;
        for (int i = MONTHS - 1; i > 0; i--) atEnd[i - 1] = atEnd[i] - joined.get(i) + resigned.get(i);
        return new WorkforceSummary(
                IntStream.range(0, MONTHS).mapToObj(i -> first.plusMonths(i).toString()).toList(),
                headcount, workforce.headcount(today.minusYears(1), country), List.of(atEnd), joined, resigned,
                workforce.split("working_format", today, country), workforce.split("contract_type", today, country),
                employees.findNewest(country, Limit.of(5)).stream().map(Employee::toDto).toList(),
                employees.findOnboarding(country, today, Limit.of(1)).stream().findFirst().map(Employee::getName).orElse(null));
    }

    private List<Integer> byMonth(String column, YearMonth first, LocalDate until, String country) {
        Map<YearMonth, Integer> counts = workforce.byMonth(column, first, until, country);
        return IntStream.range(0, MONTHS).mapToObj(i -> counts.getOrDefault(first.plusMonths(i), 0)).toList();
    }
}
