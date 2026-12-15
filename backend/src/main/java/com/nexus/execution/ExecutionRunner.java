package com.nexus.execution;

import com.nexus.core.ExecutionContext;
import com.nexus.core.StepDefinition;
import com.nexus.core.WorkflowDefinition;
import com.nexus.core.WorkflowEngine;
import com.nexus.notification.LiveUpdates;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/** Connects the pure engine to the database. No long transaction is held while calling the LLM. */
@Component
public class ExecutionRunner {
    private static final Logger log = LoggerFactory.getLogger(ExecutionRunner.class);

    private final ExecutionRepository executions;
    private final ExecutionLogRepository logs;
    private final RetryLogRepository retries;
    private final WorkflowEngine engine;
    private final ExecutionAgent agent;
    private final LiveUpdates live;
    private final JsonMapper json;

    public ExecutionRunner(ExecutionRepository executions, ExecutionLogRepository logs, RetryLogRepository retries,
                           WorkflowEngine engine, ExecutionAgent agent, LiveUpdates live, JsonMapper json) {
        this.executions = executions;
        this.logs = logs;
        this.retries = retries;
        this.engine = engine;
        this.agent = agent;
        this.live = live;
        this.json = json;
    }

    /** Returns false only if the execution FAILED (used to dead-letter the message). */
    public boolean run(Long id) {
        if (executions.claim(id, Instant.now()) == 0) return true;   // duplicate delivery or cancelled
        Execution execution = executions.findById(id).orElseThrow();
        publish(execution.getUserId(), id, ExecutionStatus.RUNNING);

        long start = System.currentTimeMillis();
        ExecutionStatus status;
        String error;
        try {
            var definition = json.readValue(execution.getDefinitionJson(), WorkflowDefinition.class);
            var context = json.readValue(execution.getContextJson(), ExecutionContext.class);
            var result = engine.run(definition, context, execution.getNextStepIndex(),
                    (step, ctx) -> agent.execute(execution, step, ctx),
                    listener(id),
                    () -> executions.findById(id).orElseThrow().getStatus() == ExecutionStatus.CANCELLED);
            status = ExecutionStatus.valueOf(result.outcome().name());
            error = Text.limit(result.error());
        } catch (Exception e) {
            log.error("Execution {} crashed", id, e);
            status = ExecutionStatus.FAILED;
            error = "Internal error while executing";
        }
        if (status != ExecutionStatus.CANCELLED
                && executions.finish(id, status, error, Instant.now(), System.currentTimeMillis() - start) > 0) {
            publish(execution.getUserId(), id, status);
        }
        return status != ExecutionStatus.FAILED;
    }

    private WorkflowEngine.Listener listener(Long id) {
        return new WorkflowEngine.Listener() {
            @Override
            public void stepSucceeded(StepDefinition step, ExecutionContext context, int next, long ms, String note) {
                logs.save(new ExecutionLog(id, step.step(), step.type(), "SUCCESS", note, ms));
                executions.saveProgress(id, json.writeValueAsString(context), next);
            }

            @Override
            public void stepRetrying(StepDefinition step, int attempt, Duration delay, String error) {
                retries.save(new RetryLog(id, step.step(), attempt, delay.toMillis(), error));
                executions.countRetry(id);
            }

            @Override
            public void stepFailed(StepDefinition step, long ms, String error) {
                logs.save(new ExecutionLog(id, step.step(), step.type(), "FAILED", error, ms));
            }

            @Override
            public void stepSkipped(StepDefinition step) {
                logs.save(new ExecutionLog(id, step.step(), step.type(), "SKIPPED", "Condition not met", 0));
            }
        };
    }

    private void publish(Long userId, Long id, ExecutionStatus status) {
        live.send(userId, Map.of("type", "execution", "id", id, "status", status.name()));
    }
}
