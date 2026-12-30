package com.employeehrm.service.ask;

import com.employeehrm.dto.QuestionAnswer;
import com.employeehrm.repository.QuestionRepository;
import com.employeehrm.security.SignedIn;
import com.employeehrm.service.ask.QuestionQuery.UnclearPlan;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Answers HR's questions from the records. Not a transaction itself, so no database connection waits while Claude thinks. */
@Service
public class QuestionService {
    private static final Logger LOG = LoggerFactory.getLogger(QuestionService.class);

    private final QuestionReader reader;
    private final QuestionRepository records;

    QuestionService(QuestionReader reader, QuestionRepository records) {
        this.reader = reader;
        this.records = records;
    }

    public QuestionAnswer answer(String question, SignedIn signedIn) {
        String country = signedIn.countryFilter();
        LocalDate today = LocalDate.now();
        QuestionPlan plan = reader.read(question.trim(), today, records.names("country"), records.names("department"));
        if (!plan.problem().isBlank()) return QuestionAnswer.cannot(plan.problem().trim());
        QuestionQuery query;
        try {
            query = new QuestionQuery(plan, country, today);
        } catch (UnclearPlan unclear) {
            LOG.warn("A question gave an unusable plan: {}", unclear.getMessage());
            return QuestionAnswer.cannot("That question couldn’t be turned into a lookup. Try asking it another way.");
        }
        List<Map<String, Object>> rows = records.rows(query);
        // Asked for only some of them, or short enough that these are all of them.
        long total = plan.limit() > 0 || rows.size() < QuestionQuery.MOST_ROWS ? rows.size() : records.count(query);
        return new QuestionAnswer(null, plan.understood().trim(), signedIn.country(), query.readable(), total, query.columns(), rows);
    }
}
