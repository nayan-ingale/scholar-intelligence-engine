package com.leap.sdi.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * Async configuration. Provides a bounded executor used to parallelise the
 * one-time Claude pre-warm at seed time (Wave 2): ~3 calls x 15 students.
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    @Bean(name = "prewarmExecutor")
    public Executor prewarmExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(64);
        executor.setThreadNamePrefix("prewarm-");
        executor.initialize();
        return executor;
    }
}
