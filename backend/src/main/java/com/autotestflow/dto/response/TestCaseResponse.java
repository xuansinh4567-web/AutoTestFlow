package com.autotestflow.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public record TestCaseResponse(Long id, Long suiteId, String name, String description, String startUrl,
                               LocalDateTime createdAt, List<TestStepResponse> steps) {}
