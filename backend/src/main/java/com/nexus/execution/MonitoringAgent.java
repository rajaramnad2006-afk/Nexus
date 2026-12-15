package com.nexus.execution;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;

/** Watches for stuck work. Assumes a single application instance. */
@Component
public class MonitoringAgent {
    private static final Logger log = LoggerFactory.getLogger(MonitoringAgent.class);
    private final ExecutionRepository executions;
    private final Dispatcher dispatcher;

    public MonitoringAgent(ExecutionRepository executions, Dispatcher dispatcher) {
        this.executions = executions;
        this.dispatcher = dispatcher;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void recoverAfterRestart() {
        int count = executions.failInterrupted(Instant.now());
        if (count > 0) log.warn("{} interrupted executions marked FAILED; they can be retried", count);
    }

    @Scheduled(fixedDelay = 30_000, initialDelay = 10_000)
    public void redispatchStale() {
        executions.findByStatusAndCreatedAtBefore(ExecutionStatus.PENDING, Instant.now().minusSeconds(60))
                .forEach(e -> {
                    try {
                        dispatcher.dispatch(e.getId());   // safe: claim() lets only one worker run it
                    } catch (Exception ex) {
                        log.warn("Re-dispatch of execution {} failed: {}", e.getId(), ex.getMessage());
                    }
                });
    }
}
