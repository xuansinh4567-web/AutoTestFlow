package com.autotestflow.dto.response;

import java.time.LocalDateTime;

public record ProjectResponse(Long id, String name, String description, String baseUrl,
                              int suiteCount, LocalDateTime createdAt) {}
