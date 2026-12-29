package com.employeehrm.service.report;

import com.employeehrm.dto.ReportView.Column;
import com.employeehrm.dto.ReportView.Figure;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/** What each report shows. `figures` are the headlines, and `measure` is what is compared by department. */
public enum Report {
    EMPLOYEES(
            "Job title:title,Lead:lead,Location:location,Contract:type,Working format:format,Status:status:status,Start date:start:date,Last working day:lastDay:date,Email:email",
            t -> List.of(number("Employees", t.rows()), number("Onboarding", t.count("Onboarding")), number("Offboarding", t.count("Offboarding"))),
            "Employees by department", "number", Totals::rows),
    LEAVE(
            "Type:kind,First day:from:date,Last day:to:date,Working days:days:number,Status:status:status,Reason:reason",
            t -> List.of(number("Requests", t.rows()), number("Approved", t.count("Approved")), number("Pending", t.count("Pending"))),
            "Working days by department", "number", t -> t.sum("days")),
    BALANCES(
            "Allowance:allowance:number,Used or booked:used:number,Left:left:number",
            t -> List.of(number("Days left", t.sum("left")), number("Used or booked", t.sum("used")), new Figure("Average left", t.average("left"), "decimal")),
            "Days left by department", "number", t -> t.sum("left")),
    MOVEMENT(
            "Job title:title,Change:change,Date:date:date",
            t -> List.of(number("Joiners", t.count("Joiner")), number("Leavers", t.count("Leaver"))),
            "Changes by department", "number", Totals::rows),
    ATTENDANCE(
            "On time:onTime:number,Late:late:number,Absent:absent:number,On leave:onLeave:number",
            t -> List.of(new Figure("On time", t.onTimeRate(), "percent"), new Figure("Late", t.sum("late"), "days"), new Figure("Absent", t.sum("absent"), "days")),
            "On time by department", "percent", Totals::onTimeRate),
    PAY(
            "Job title:title,Monthly (USD):salary:money,Yearly (USD):yearly:money",
            t -> List.of(new Figure("Monthly total", t.sum("salary"), "money"), new Figure("Yearly total", t.sum("yearly"), "money"), new Figure("Average monthly", t.average("salary"), "money")),
            "Monthly pay by department", "money", t -> t.sum("salary"));

    final List<Column> columns;
    final Function<Totals, List<Figure>> figures;
    final String measureLabel;
    final String measureType;
    final ToDoubleFunction<Totals> measure;

    /** `columns` holds "Label:id:type" after the name and department every report starts with. */
    Report(String columns, Function<Totals, List<Figure>> figures, String measureLabel, String measureType, ToDoubleFunction<Totals> measure) {
        this.columns = Arrays.stream(("Employee:name,Department:department," + columns).split(",")).map(text -> text.split(":"))
                .map(part -> new Column(part[1], part[0], part.length > 2 ? part[2] : null)).toList();
        this.figures = figures;
        this.measureLabel = measureLabel;
        this.measureType = measureType;
        this.measure = measure;
    }

    public static Optional<Report> find(String id) {
        return Arrays.stream(values()).filter(report -> report.name().equalsIgnoreCase(id)).findFirst();
    }

    private static Figure number(String label, double value) {
        return new Figure(label, value, "number");
    }
}
