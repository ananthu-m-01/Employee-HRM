package com.employeehrm.config;

import com.employeehrm.service.AbsenceService;
import java.util.concurrent.TimeUnit;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/** Every hour, because the day ends at a different time in each country. */
@Configuration
@EnableScheduling
@ConditionalOnProperty("hrm.mark-absences")
class AbsenceSchedule {
    private final AbsenceService absences;

    AbsenceSchedule(AbsenceService absences) {
        this.absences = absences;
    }

    @Scheduled(initialDelay = 10, fixedDelay = 3600, timeUnit = TimeUnit.SECONDS)
    void update() {
        absences.update();
    }
}
