package com.employeehrm.leave;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record LeaveDto(
        Long id,
        @NotNull(message = "Choose who the leave is for.") Long employeeId,
        @NotNull(message = "Choose a type.") @Pattern(regexp = "Annual leave|Sick leave|Parental leave|Unpaid leave", message = "Choose a type from the list.") String kind,
        @NotNull(message = "Choose the first day.") LocalDate from,
        @NotNull(message = "Choose the last day.") LocalDate to,
        String status,
        @Size(max = 200, message = "Use 200 characters or fewer.") String reason) {

    /** The only change a saved request allows. */
    public record Decision(@NotNull(message = "Choose a decision.") @Pattern(regexp = "pending|approved|declined", message = "Choose approved, declined or pending.") String status) {}
}
