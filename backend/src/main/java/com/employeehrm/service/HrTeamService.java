package com.employeehrm.service;

import com.employeehrm.dto.HrLeadDto;
import com.employeehrm.model.HrLead;
import com.employeehrm.repository.EmployeeRepository;
import com.employeehrm.repository.HrTeamRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class HrTeamService {
    private final HrTeamRepository team;
    private final EmployeeRepository employees;

    HrTeamService(HrTeamRepository team, EmployeeRepository employees) {
        this.team = team;
        this.employees = employees;
    }

    /** The global head first, who looks after everyone, then the countries with the most employees. */
    public List<HrLeadDto> all() {
        List<HrLead> people = team.findAll();
        Map<Long, String> names = people.stream().collect(Collectors.toMap(HrLead::getId, HrLead::getName));
        Map<String, Long> byCountry = employees.countByCountry().stream()
                .collect(Collectors.toMap(EmployeeRepository.CountryCount::getCountry, EmployeeRepository.CountryCount::getTotal));
        long everyone = byCountry.values().stream().mapToLong(Long::longValue).sum();
        return people.stream()
                .map(person -> new HrLeadDto(
                        person.getId(), person.getName(), person.getEmail(), person.getTitle(), person.getCountry(), person.getCity(), person.getStartDate(),
                        person.getManagerId() == null ? null : names.get(person.getManagerId()),
                        person.getCountry() == null ? everyone : byCountry.getOrDefault(person.getCountry(), 0L)))
                .sorted(Comparator.comparing((HrLeadDto person) -> person.country() != null)
                        .thenComparing(Comparator.comparingLong(HrLeadDto::employees).reversed())
                        .thenComparing(HrLeadDto::name))
                .toList();
    }
}
