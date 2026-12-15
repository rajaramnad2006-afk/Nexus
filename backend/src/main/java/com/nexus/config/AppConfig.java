package com.nexus.config;

import com.nexus.core.RetryPolicy;
import com.nexus.core.WorkflowEngine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.time.Duration;

@Configuration
public class AppConfig {

    @Bean
    WorkflowEngine workflowEngine(@Value("${nexus.retry.max-attempts}") int attempts,
                                  @Value("${nexus.retry.initial-delay}") Duration initial,
                                  @Value("${nexus.retry.multiplier}") double multiplier,
                                  @Value("${nexus.retry.max-delay}") Duration max) {
        return new WorkflowEngine(new RetryPolicy(attempts, initial, multiplier, max), Thread::sleep);
    }

    /**
     * Small pool: friendly to an 8 GB laptop. A full queue rejects the job (it must never run on the
     * committing thread); the row stays PENDING and the MonitoringAgent dispatches it later.
     */
    @Bean
    ThreadPoolTaskExecutor executionPool() {
        ThreadPoolTaskExecutor pool = new ThreadPoolTaskExecutor();
        pool.setCorePoolSize(2);
        pool.setMaxPoolSize(4);
        pool.setQueueCapacity(100);
        pool.setThreadNamePrefix("exec-");
        return pool;
    }
}
