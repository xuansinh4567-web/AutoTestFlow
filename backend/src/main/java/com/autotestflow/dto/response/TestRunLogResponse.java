package com.autotestflow.dto.response;

import com.autotestflow.entity.enums.StepAction;
import com.autotestflow.entity.enums.StepStatus;

import java.time.LocalDateTime;

public record TestRunLogResponse(Long id, Integer stepOrder, StepAction action, StepStatus status,
                                 String message, Long durationMs, boolean hasScreenshot,
                                 LocalDateTime createdAt) {}
