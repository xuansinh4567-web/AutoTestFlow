package com.autotestflow.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TestSuiteRequest(
        @NotBlank @Size(max = 150) String name,
        @Size(max = 1000) String description
) {}
