package com.nexus.core;

import java.time.Duration;
import java.util.function.BooleanSupplier;

/**
 * Runs the steps one by one. It knows nothing about Spring or databases:
 * side effects go through StepHandler, progress is reported through Listener.
 */
public final class WorkflowEngine {

    public enum Outcome { SUCCESS, FAILED, CANCELLED }

    public interface StepHandler {
        ExecutionContext execute(StepDefinition step, ExecutionContext context) throws Exception;
    }

    public interface Listener {
        void stepSucceeded(StepDefinition step, ExecutionContext context, int nextIndex, long millis, String note);
        void stepRetrying(StepDefinition step, int failedAttempt, Duration delay, String error);
        void stepFailed(StepDefinition step, long millis, String error);
        void stepSkipped(StepDefinition step);
    }

    public interface Sleeper {
        void sleep(Duration duration) throws InterruptedException;
    }

    public record Result(Outcome outcome, String error) { }

    private final RetryPolicy retryPolicy;
    private final Sleeper sleeper;

    public WorkflowEngine(RetryPolicy retryPolicy, Sleeper sleeper) {
        this.retryPolicy = retryPolicy;
        this.sleeper = sleeper;
    }

    /** @param startIndex 0 for a new run; the failed step's index for a replay. */
    public Result run(WorkflowDefinition definition, ExecutionContext context, int startIndex,
                      StepHandler handler, Listener listener, BooleanSupplier cancelled) {
        var steps = definition.steps();
        for (int i = startIndex; i < steps.size(); i++) {
            if (cancelled.getAsBoolean()) return new Result(Outcome.CANCELLED, null);
            StepDefinition step = steps.get(i);
            long start = System.nanoTime();

            if (step.type() == StepType.CONDITION_CHECK) {
                if (context.analysis() == null) {
                    listener.stepFailed(step, 0, "No analysis available for condition");
                    return new Result(Outcome.FAILED, "No analysis available for condition");
                }
                boolean matched = matches(step.condition(), context.analysis());
                listener.stepSucceeded(step, context, i + 1, elapsed(start), step.condition() + " = " + matched);
                if (!matched) {
                    for (int j = i + 1; j < steps.size(); j++) listener.stepSkipped(steps.get(j));
                    return new Result(Outcome.SUCCESS, null);
                }
                continue;
            }

            for (int attempt = 1; ; attempt++) {
                try {
                    context = handler.execute(step, context);
                    listener.stepSucceeded(step, context, i + 1, elapsed(start), "OK");
                    break;
                } catch (Exception e) {
                    String error = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                    if (e instanceof NonRetryableException || attempt >= retryPolicy.maxAttempts()) {
                        listener.stepFailed(step, elapsed(start), error);
                        return new Result(Outcome.FAILED, error);
                    }
                    Duration delay = retryPolicy.delayAfter(attempt);
                    listener.stepRetrying(step, attempt, delay, error);
                    try {
                        sleeper.sleep(delay);
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                        listener.stepFailed(step, elapsed(start), "Interrupted");
                        return new Result(Outcome.FAILED, "Interrupted");
                    }
                    if (cancelled.getAsBoolean()) return new Result(Outcome.CANCELLED, null);
                }
            }
        }
        return new Result(Outcome.SUCCESS, null);
    }

    private static boolean matches(Condition condition, Analysis a) {
        return switch (condition) {
            case NEGATIVE -> a.sentiment() == Sentiment.NEGATIVE;
            case POSITIVE -> a.sentiment() == Sentiment.POSITIVE;
            case URGENT -> a.priority() == Priority.HIGH || a.priority() == Priority.CRITICAL;
        };
    }

    private static long elapsed(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }
}
