package com.employeehrm.controller;

import com.employeehrm.dto.QuestionAnswer;
import com.employeehrm.dto.QuestionDto;
import com.employeehrm.security.SignedIn;
import com.employeehrm.service.ask.QuestionService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** A POST, so questions stay out of addresses and logs. */
@RestController
class QuestionController {
    private final QuestionService questions;

    QuestionController(QuestionService questions) {
        this.questions = questions;
    }

    @PostMapping("/api/questions")
    QuestionAnswer ask(@Valid @RequestBody QuestionDto data, @AuthenticationPrincipal SignedIn signedIn) {
        return questions.answer(data.question(), signedIn);
    }
}
