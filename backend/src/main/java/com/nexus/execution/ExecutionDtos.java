package com.nexus.execution;

import java.time.Instant;
import java.util.List;

public final class ExecutionDtos {
    private ExecutionDtos() { }

    public record ExecutionResponse(Long id, Long workflowId, ExecutionStatus status, String errorMessage,
                                    int retryCount, Instant createdAt, Instant startedAt, Instant finishedAt,
                                    Long durationMs) {
        public static ExecutionResponse of(Execution e) {
            return new ExecutionResponse(e.getId(), e.getWorkflowId(), e.getStatus(), e.getErrorMessage(),
                    e.getRetryCount(), e.getCreatedAt(), e.getStartedAt(), e.getFinishedAt(), e.getDurationMs());
        }
    }

    public record ExecutionDetail(ExecutionResponse execution, List<ExecutionLog> steps, List<RetryLog> retries) { }
}
