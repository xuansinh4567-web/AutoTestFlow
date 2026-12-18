package com.autotestflow.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ClockConfig {

    /** Inject Clock thay vì gọi LocalDate.now() trực tiếp → test có thể cố định thời gian. */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
