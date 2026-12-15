package com.nexus.execution;

import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/** Default: an in-process thread pool, no extra services needed. */
@Component
@Profile("!rabbit")
public class AsyncDispatcher implements Dispatcher {
    private final ExecutionRunner runner;

    public AsyncDispatcher(ExecutionRunner runner) { this.runner = runner; }

    @Override
    @Async("executionPool")
    public void dispatch(Long executionId) {
        runner.run(executionId);
    }
}
