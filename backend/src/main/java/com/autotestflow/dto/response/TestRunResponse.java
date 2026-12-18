package com.autotestflow.dto.response;

import com.autotestflow.entity.enums.RunStatus;

import java.time.LocalDateTime;
import java.util.List;

public record TestRunResponse(Long id, Long testCaseId, String testCaseName, RunStatus status,
                              LocalDateTime startedAt, LocalDateTime finishedAt, Long durationMs,
                              Integer totalSteps, Integer passedSteps, String errorMessage,
                              LocalDateTime createdAt, List<TestRunLogResponse> logs) {}
