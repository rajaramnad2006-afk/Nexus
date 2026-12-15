package com.nexus.analytics;

import com.nexus.core.StepType;
import com.nexus.execution.ExecutionLogRepository;
import com.nexus.execution.ExecutionRepository;
import com.nexus.execution.ExecutionStatus;
import com.nexus.workflow.WorkflowRepository;
import com.nexus.workflow.WorkflowStatus;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.Serializable;
import java.util.List;

@Service
public class AnalyticsService {
    public record Summary(long totalWorkflows, long activeWorkflows, long successful, long failed, long pending,
                          double averageDurationMs, long aiCalls, long aiFailures, double averageAiMs)
            implements Serializable { }

    private static final List<StepType> AI_STEPS = List.of(StepType.CLASSIFY, StepType.SENTIMENT_ANALYSIS);

    private final WorkflowRepository workflows;
    private final ExecutionRepository executions;
    private final ExecutionLogRepository logs;

    public AnalyticsService(WorkflowRepository workflows, ExecutionRepository executions, ExecutionLogRepository logs) {
        this.workflows = workflows;
        this.executions = executions;
        this.logs = logs;
    }

    /** Cached only with the "redis" profile (10 second TTL). */
    @Cacheable(value = "analytics", key = "#p0")
    @Transactional(readOnly = true)
    public Summary summary(Long userId) {
        long ok = logs.countSteps(userId, AI_STEPS, "SUCCESS");
        long bad = logs.countSteps(userId, AI_STEPS, "FAILED");
        return new Summary(
                workflows.countByUserIdAndDeletedFalse(userId),
                workflows.countByUserIdAndStatusAndDeletedFalse(userId, WorkflowStatus.ACTIVE),
                executions.countByUserIdAndStatus(userId, ExecutionStatus.SUCCESS),
                executions.countByUserIdAndStatus(userId, ExecutionStatus.FAILED),
                executions.countByUserIdAndStatus(userId, ExecutionStatus.PENDING),
                orZero(executions.averageDuration(userId)),
                ok + bad, bad,
                orZero(logs.averageStepDuration(userId, AI_STEPS)));
    }

    private static double orZero(Double value) {
        return value == null ? 0 : value;
    }
}
