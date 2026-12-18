package com.autotestflow.dto.response;

import java.time.LocalDate;

public record DailyStatsResponse(LocalDate date, long passed, long failed, long error) {}
