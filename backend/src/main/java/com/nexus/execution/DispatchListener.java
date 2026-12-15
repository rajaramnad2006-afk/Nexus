package com.nexus.execution;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Dispatches only after the row is committed, so a worker can always find it. */
@Component
public class DispatchListener {
    private static final Logger log = LoggerFactory.getLogger(DispatchListener.class);
    private final Dispatcher dispatcher;

    public DispatchListener(Dispatcher dispatcher) { this.dispatcher = dispatcher; }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(ExecutionRequested event) {
        try {
            dispatcher.dispatch(event.executionId());
        } catch (Exception e) {
            // the row stays PENDING and the MonitoringAgent dispatches it again
            log.warn("Could not dispatch execution {}", event.executionId(), e);
        }
    }
}
