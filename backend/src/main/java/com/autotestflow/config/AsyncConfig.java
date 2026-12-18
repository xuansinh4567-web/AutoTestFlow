package com.autotestflow.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Configuration
@EnableAsync
public class AsyncConfig {

    public static final String TEST_RUN_EXECUTOR = "testRunThreadPool";

    /**
     * Pool riêng cho Selenium: mỗi thread mở 1 Chrome nên giữ pool nhỏ để không "ngộp" RAM máy cá nhân.
     * Run vượt quá pool sẽ nằm trong queue với status PENDING.
     */
    @Bean(name = TEST_RUN_EXECUTOR)
    public Executor testRunThreadPool(@Value("${app.executor.core-pool-size:2}") int core,
                                    @Value("${app.executor.max-pool-size:4}") int max,
                                    @Value("${app.executor.queue-capacity:50}") int queue) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(core);
        executor.setMaxPoolSize(max);
        executor.setQueueCapacity(queue);
        executor.setThreadNamePrefix("test-run-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(60);
        executor.initialize();
        return executor;
    }
}
