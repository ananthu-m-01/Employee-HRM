package com.employeehrm.controller;

import com.employeehrm.dto.HrLeadDto;
import com.employeehrm.service.HrTeamService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Who runs HR in each country. For viewing only. */
@RestController
@RequestMapping("/api/hr-team")
class HrTeamController {
    private final HrTeamService team;

    HrTeamController(HrTeamService team) {
        this.team = team;
    }

    @GetMapping
    List<HrLeadDto> all() {
        return team.all();
    }
}
