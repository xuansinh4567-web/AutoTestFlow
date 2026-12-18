package com.autotestflow.dto.response;

import java.time.LocalDateTime;

public record TestSuiteResponse(Long id, Long projectId, String name, String description,
                                int caseCount, LocalDateTime createdAt) {}
