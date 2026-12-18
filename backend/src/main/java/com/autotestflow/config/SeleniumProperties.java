package com.autotestflow.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.selenium")
public record SeleniumProperties(
        boolean headless,
        String remoteUrl,
        int defaultTimeoutMs,
        int pageLoadTimeoutMs,
        int windowWidth,
        int windowHeight,
        String screenshotDir
) {
    public boolean isRemote() {
        return remoteUrl != null && !remoteUrl.isBlank();
    }
}
