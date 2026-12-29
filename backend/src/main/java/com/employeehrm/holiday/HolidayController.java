package com.employeehrm.holiday;

import com.employeehrm.common.InvalidRequestException;
import com.employeehrm.common.NotFoundException;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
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
@Transactional
class HolidayController {
    private final HolidayRepository holidays;

    HolidayController(HolidayRepository holidays) {
        this.holidays = holidays;
    }

    @GetMapping
    @Transactional(readOnly = true)
    List<HolidayDto> all() {
        return holidays.findAllByOrderById().stream().map(Holiday::toDto).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    HolidayDto add(@Valid @RequestBody HolidayDto data) {
        checkNew(data, 0L);
        return holidays.saveAndFlush(new Holiday(data)).toDto();
    }

    @PutMapping("/{id}")
    HolidayDto update(@PathVariable Long id, @Valid @RequestBody HolidayDto data) {
        Holiday holiday = find(id);
        checkNew(data, id);
        holiday.apply(data);
        return holidays.saveAndFlush(holiday).toDto();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long id) {
        holidays.delete(find(id));
    }

    private Holiday find(Long id) {
        return holidays.findById(id).orElseThrow(() -> new NotFoundException("This holiday"));
    }

    private void checkNew(HolidayDto data, Long id) {
        if (holidays.existsByNameIgnoreCaseAndDateAndCountryAndIdNot(data.name().trim(), data.date(), data.country(), id)) {
            throw new InvalidRequestException("name", "This holiday is already on that date.");
        }
    }
}
