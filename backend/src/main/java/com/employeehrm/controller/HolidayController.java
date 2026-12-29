package com.employeehrm.controller;

import com.employeehrm.dto.HolidayDto;
import com.employeehrm.security.SignedIn;
import com.employeehrm.service.HolidayService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/holidays")
class HolidayController {
    private final HolidayService holidays;

    HolidayController(HolidayService holidays) {
        this.holidays = holidays;
    }

    @GetMapping
    List<HolidayDto> all(@AuthenticationPrincipal SignedIn signedIn) {
        return holidays.all(signedIn);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    HolidayDto add(@Valid @RequestBody HolidayDto data) {
        return holidays.add(data);
    }

    @PutMapping("/{id}")
    HolidayDto update(@PathVariable Long id, @Valid @RequestBody HolidayDto data) {
        return holidays.update(id, data);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long id) {
        holidays.delete(id);
    }
}
