package com.employeehrm.service.report;

import com.employeehrm.dto.ReportView;
import com.employeehrm.dto.ReportView.Bar;
import com.employeehrm.dto.ReportView.Column;
import com.employeehrm.dto.ReportView.Measure;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reports over everyone. The app gets the figures and the first rows; the file has every row. */
@Service
@Transactional(readOnly = true, timeout = 120)
public class ReportService {
    private final ReportRows source;

    ReportService(ReportRows source) {
        this.source = source;
    }

    public ReportView view(Report report, ReportFilter filter, int limit) {
        int most = Math.clamp(limit, 1, 1000);
        List<Map<String, Object>> rows = new ArrayList<>();
        Totals totals = new Totals();
        Map<String, Totals> byDepartment = new TreeMap<>();
        source.each(report, filter, row -> {
            if (rows.size() < most) rows.add(row);
            totals.add(row);
            byDepartment.computeIfAbsent((String) row.get("department"), name -> new Totals()).add(row);
        });
        List<Bar> breakdown = byDepartment.entrySet().stream()
                .map(entry -> new Bar(entry.getKey(), report.measure.applyAsDouble(entry.getValue())))
                .sorted(Comparator.comparingDouble(Bar::value).reversed()).toList();
        return new ReportView(report.columns, rows, totals.rows(), report.figures.apply(totals), new Measure(report.measureLabel, report.measureType), breakdown);
    }

    public void write(Report report, ReportFilter filter, PrintWriter file) {
        file.write('\uFEFF'); // tells Excel the file is UTF-8, so accents survive
        file.write(Csv.line(report.columns.stream().map(Column::label).toList()));
        source.each(report, filter, row -> file.write(Csv.line(report.columns.stream().map(column -> row.get(column.id())).toList())));
    }
}
