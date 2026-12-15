package com.nexus.core;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CoreTest {
    private final RetryPolicy policy = new RetryPolicy(3, Duration.ofMillis(100), 2, Duration.ofSeconds(1));
    private final List<Duration> sleeps = new ArrayList<>();
    private final WorkflowEngine engine = new WorkflowEngine(policy, sleeps::add);
    private final RuleBasedAnalyzer analyzer = new RuleBasedAnalyzer();

    private static WorkflowDefinition urgentFlow() {
        return new RuleBasedPlanner().plan("Classify complaints, save them and notify if urgent");
    }

    private static final class Recorder implements WorkflowEngine.Listener {
        final List<String> events = new ArrayList<>();
        public void stepSucceeded(StepDefinition s, ExecutionContext c, int next, long ms, String note) { events.add("OK " + s.type()); }
        public void stepRetrying(StepDefinition s, int attempt, Duration d, String error) { events.add("RETRY " + s.type()); }
        public void stepFailed(StepDefinition s, long ms, String error) { events.add("FAIL " + s.type()); }
        public void stepSkipped(StepDefinition s) { events.add("SKIP " + s.type()); }
    }

    private WorkflowEngine.StepHandler handler(AtomicInteger notifyFailures) {
        return (step, ctx) -> {
            if (step.type() == StepType.CLASSIFY) return ctx.withAnalysis(analyzer.analyse(ctx.message()));
            if (step.type() == StepType.SEND_NOTIFICATION && notifyFailures.getAndDecrement() > 0) {
                throw new IllegalStateException("mail server down");
            }
            return ctx;
        };
    }

    private WorkflowEngine.Result run(String message, int failures, Recorder recorder) {
        return engine.run(urgentFlow(), new ExecutionContext(message, 1L, null), 0,
                handler(new AtomicInteger(failures)), recorder, () -> false);
    }

    @Test
    void plannerOutputIsValid() {
        DefinitionValidator.validate(urgentFlow());
        assertEquals(5, urgentFlow().steps().size());
    }

    @Test
    void validatorRejectsConditionBeforeAnalysis() {
        var bad = new WorkflowDefinition("x", List.of(
                new StepDefinition(1, StepType.RECEIVE_INPUT, null),
                new StepDefinition(2, StepType.CONDITION_CHECK, Condition.URGENT)));
        assertThrows(InvalidDefinitionException.class, () -> DefinitionValidator.validate(bad));
    }

    @Test
    void duplicatePaymentIsHighPriorityPayment() {
        Analysis a = analyzer.analyse("My payment was deducted twice");
        assertEquals(Category.PAYMENT, a.category());
        assertEquals(Priority.HIGH, a.priority());
        assertEquals(Department.PAYMENT_SUPPORT, a.department());
    }

    @Test
    void transientFailureIsRetriedWithBackoff() {
        Recorder r = new Recorder();
        var result = run("payment deducted twice", 2, r);
        assertEquals(WorkflowEngine.Outcome.SUCCESS, result.outcome());
        assertEquals(List.of(Duration.ofMillis(100), Duration.ofMillis(200)), sleeps);
    }

    @Test
    void permanentFailureStopsAfterMaxAttempts() {
        Recorder r = new Recorder();
        var result = run("payment deducted twice", 99, r);
        assertEquals(WorkflowEngine.Outcome.FAILED, result.outcome());
        assertEquals(2, sleeps.size());
        assertTrue(r.events.contains("FAIL SEND_NOTIFICATION"));
    }

    @Test
    void falseConditionSkipsRemainingSteps() {
        Recorder r = new Recorder();
        var result = run("great service, thank you", 0, r);
        assertEquals(WorkflowEngine.Outcome.SUCCESS, result.outcome());
        assertTrue(r.events.contains("SKIP SEND_NOTIFICATION"));
    }

    @Test
    void cancelledRunStopsImmediately() {
        Recorder r = new Recorder();
        var result = engine.run(urgentFlow(), new ExecutionContext("x", null, null), 0,
                handler(new AtomicInteger()), r, () -> true);
        assertEquals(WorkflowEngine.Outcome.CANCELLED, result.outcome());
        assertTrue(r.events.isEmpty());
    }

    @Test
    void rateLimiterResetsAfterWindow() {
        AtomicLong now = new AtomicLong();
        RateLimiter limiter = new RateLimiter(2, 1000, now::get);
        assertTrue(limiter.tryAcquire("a"));
        assertTrue(limiter.tryAcquire("a"));
        assertFalse(limiter.tryAcquire("a"));
        now.set(1000);
        assertTrue(limiter.tryAcquire("a"));
    }
}
