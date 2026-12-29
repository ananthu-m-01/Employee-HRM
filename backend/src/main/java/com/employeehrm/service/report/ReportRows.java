package com.employeehrm.service.report;

import com.employeehrm.repository.ReportRepository;
import com.employeehrm.service.LeaveBook;
import com.employeehrm.service.LeaveBooks;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Component;

/** Builds each report's rows, handing them over one by one. */
@Component
class ReportRows {
    private final ReportRepository reports;
    private final LeaveBooks books;

    private interface RowReader {
        void read(ResultSet row, Map<String, Object> into) throws SQLException;
    }

    ReportRows(ReportRepository reports, LeaveBooks books) {
        this.reports = reports;
        this.books = books;
    }

    void each(Report report, ReportFilter filter, Consumer<Map<String, Object>> sink) {
        LocalDate today = LocalDate.now();
        String department = filter.department();
        switch (report) {
            case EMPLOYEES -> reports.eachEmployee(filter.country(), department, row(sink, (row, into) -> {
                into.put("title", row.getString("title"));
                into.put("lead", row.getString("lead_name"));
                into.put("location", row.getString("location"));
                into.put("type", row.getString("contract_type"));
                into.put("format", row.getString("working_format"));
                into.put("status", row.getString("status"));
                into.put("start", row.getObject("start_date", LocalDate.class));
                into.put("lastDay", row.getObject("last_day", LocalDate.class));
                into.put("email", row.getString("email"));
            }));
            case PAY -> reports.eachEmployee(filter.country(), department, row(sink, (row, into) -> {
                into.put("title", row.getString("title"));
                into.put("salary", row.getBigDecimal("salary"));
                into.put("yearly", row.getBigDecimal("salary").multiply(BigDecimal.valueOf(12)));
            }));
            case MOVEMENT -> reports.eachMovement(filter.country(), department, filter.from(), filter.to(), row(sink, (row, into) -> {
                into.put("id", row.getLong("id") + "-" + row.getString("change"));
                into.put("title", row.getString("title"));
                into.put("change", row.getString("change"));
                into.put("date", row.getObject("moved_on", LocalDate.class));
            }));
            case BALANCES -> {
                LeaveBook book = books.open(filter.country());
                reports.eachEmployee(filter.country(), department, row(sink, (row, into) -> {
                    var balance = book.balance(row.getLong("id"), row.getObject("start_date", LocalDate.class), row.getInt("leave_taken"), today.getYear());
                    into.put("allowance", balance.allowance());
                    into.put("used", balance.used());
                    into.put("left", balance.left());
                }));
            }
            case ATTENDANCE -> {
                LeaveBook book = books.open(filter.country());
                reports.eachEmployee(filter.country(), department, row(sink, (row, into) -> {
                    long id = row.getLong("id");
                    var days = SampleAttendance.last(id, row.getObject("start_date", LocalDate.class), today, day -> book.isAway(id, day));
                    into.put("onTime", days.onTime());
                    into.put("late", days.late());
                    into.put("absent", days.absent());
                    into.put("onLeave", days.onLeave());
                }));
            }
            case LEAVE -> leave(filter, sink);
        }
    }

    private void leave(ReportFilter filter, Consumer<Map<String, Object>> sink) {
        LeaveBook book = books.open(filter.country());
        book.all().stream()
                .filter(request -> filter.department().isEmpty() || filter.department().equals(request.department()))
                .filter(request -> !request.from().isAfter(filter.to()) && !request.to().isBefore(filter.from()))
                .sorted(Comparator.comparing(request -> request.from()))
                .forEach(request -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", request.id().toString());
                    row.put("name", request.name());
                    row.put("department", request.department());
                    row.put("kind", request.kind());
                    row.put("from", request.from());
                    row.put("to", request.to());
                    row.put("days", book.workingDays(request.from(), request.to()));
                    row.put("status", Character.toUpperCase(request.status().charAt(0)) + request.status().substring(1));
                    row.put("reason", request.reason());
                    sink.accept(row);
                });
    }

    /** Every report starts with the person's name and department. */
    private static RowCallbackHandler row(Consumer<Map<String, Object>> sink, RowReader reader) {
        return result -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", result.getString("id"));
            row.put("name", result.getString("name"));
            row.put("department", result.getString("department"));
            reader.read(result, row);
            sink.accept(row);
        };
    }
}
