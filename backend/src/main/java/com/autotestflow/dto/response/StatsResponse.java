package com.autotestflow.dto.response;

public record StatsResponse(long totalRuns, long passed, long failed, long error,
                            long running, long pending, double passRate, Long avgDurationMs) {}
