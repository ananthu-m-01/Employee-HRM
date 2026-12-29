package com.employeehrm.dto;

import java.util.List;
import java.util.Map;

/** Monthly lists run from the oldest month to this one. `newcomer` is left out when nobody is onboarding. */
public record WorkforceSummary(
        List<String> months, int headcount, int headcountLastYear, List<Integer> headcountByMonth, List<Integer> joined, List<Integer> resigned,
        Map<String, Integer> formats, Map<String, Integer> types, List<EmployeeDto> newest, String newcomer) {}
