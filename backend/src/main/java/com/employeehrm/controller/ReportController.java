package com.employeehrm.controller;

import com.employeehrm.dto.ReportView;
import com.employeehrm.exception.NotFoundException;
import com.employeehrm.security.SignedIn;
import com.employeehrm.service.report.Report;
import com.employeehrm.service.report.ReportFilter;
import com.employeehrm.service.report.ReportService;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Locale;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports/{id}")
class ReportController {
    private final ReportService reports;

    ReportController(ReportService reports) {
        this.reports = reports;
    }

    @GetMapping
    ReportView view(
            @PathVariable String id, @RequestParam(defaultValue = "") String department, @RequestParam(defaultValue = "0001-01-01") LocalDate from,
            @RequestParam(defaultValue = "9999-12-31") LocalDate to, @RequestParam(defaultValue = "100") int limit,
            @AuthenticationPrincipal SignedIn signedIn) {
        return reports.view(find(id), new ReportFilter(signedIn.countryFilter(), department, from, to), limit);
    }

    /** Every row, as a CSV file. */
    @GetMapping("/file")
    void file(
            @PathVariable String id, @RequestParam(defaultValue = "") String department, @RequestParam(defaultValue = "0001-01-01") LocalDate from,
            @RequestParam(defaultValue = "9999-12-31") LocalDate to, @AuthenticationPrincipal SignedIn signedIn, HttpServletResponse response) throws IOException {
        Report report = find(id);
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + report.name().toLowerCase(Locale.ROOT) + ".csv\"");
        reports.write(report, new ReportFilter(signedIn.countryFilter(), department, from, to), response.getWriter());
    }

    private static Report find(String id) {
        return Report.find(id).orElseThrow(() -> new NotFoundException("This report"));
    }
}
