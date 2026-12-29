package com.employeehrm.service;

import com.employeehrm.dto.HolidayDto;
import com.employeehrm.exception.InvalidRequestException;
import com.employeehrm.exception.NotFoundException;
import com.employeehrm.model.Holiday;
import com.employeehrm.repository.HolidayRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class HolidayService {
    private final HolidayRepository holidays;

    HolidayService(HolidayRepository holidays) {
        this.holidays = holidays;
    }

    @Transactional(readOnly = true)
    public List<HolidayDto> all() {
        return holidays.findAllByOrderById().stream().map(Holiday::toDto).toList();
    }

    public HolidayDto add(HolidayDto data) {
        checkNew(data, 0L);
        return holidays.saveAndFlush(new Holiday(data)).toDto();
    }

    public HolidayDto update(Long id, HolidayDto data) {
        Holiday holiday = find(id);
        checkNew(data, id);
        holiday.apply(data);
        return holidays.saveAndFlush(holiday).toDto();
    }

    public void delete(Long id) {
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
