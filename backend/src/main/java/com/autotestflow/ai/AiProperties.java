package com.autotestflow.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Cấu hình Gemini. API key chỉ đọc từ biến môi trường GEMINI_API_KEY — không bao giờ commit vào repo.
 */
@ConfigurationProperties(prefix = "app.ai.gemini")
public record AiProperties(
        String apiKey,
        String model,
        String baseUrl,
        int timeoutMs,
        int maxPageElements
) {
    public boolean enabled() {
        return apiKey != null && !apiKey.isBlank();
    }
}
