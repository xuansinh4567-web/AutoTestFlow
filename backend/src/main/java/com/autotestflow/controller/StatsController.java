package com.autotestflow.controller;

import com.autotestflow.dto.response.DailyStatsResponse;
import com.autotestflow.dto.response.FailingCaseResponse;
import com.autotestflow.dto.response.StatsResponse;
import com.autotestflow.service.StatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;

    @GetMapping
    public StatsResponse summary() {
        return statsService.summary();
    }

    @GetMapping("/daily")
    public List<DailyStatsResponse> daily(@RequestParam(defaultValue = "14") int days) {
        return statsService.daily(days);
    }

    @GetMapping("/top-failing")
    public List<FailingCaseResponse> topFailing(@RequestParam(defaultValue = "5") int limit) {
        return statsService.topFailing(limit);
    }
}
