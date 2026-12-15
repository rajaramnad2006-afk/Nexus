package com.nexus.core;

/** Data that flows from one step to the next. Saved after every step so a replay can resume. */
public record ExecutionContext(String message, Long customerId, Analysis analysis) {
    public ExecutionContext withAnalysis(Analysis a) {
        return new ExecutionContext(message, customerId, a);
    }
}
