package com.autotestflow.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProjectRequest(
        @NotBlank @Size(max = 150) String name,
        @Size(max = 1000) String description,
        // Step NAVIGATE "/login" được nối sau Base URL → chỉ nhận URL web đầy đủ (hoặc để trống)
        @Size(max = 500)
        @Pattern(regexp = "^(https?://\\S+)?$", flags = Pattern.Flag.CASE_INSENSITIVE,
                message = "must start with http:// or https://")
        String baseUrl
) {}
