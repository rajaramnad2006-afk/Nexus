package com.nexus.execution;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "workflow_executions")
public class Execution {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "workflow_id")
    private Long workflowId;
    @Column(name = "user_id")
    private Long userId;
    @Column(name = "event_id")
    private Long eventId;
    @Enumerated(EnumType.STRING)
    private ExecutionStatus status;
    @Column(name = "definition_json")
    private String definitionJson;
    @Column(name = "context_json")
    private String contextJson;
    @Column(name = "next_step_index")
    private int nextStepIndex;
    @Column(name = "retry_count")
    private int retryCount;
    @Column(name = "error_message")
    private String errorMessage;
    @Column(name = "created_at")
    private Instant createdAt;
    @Column(name = "started_at")
    private Instant startedAt;
    @Column(name = "finished_at")
    private Instant finishedAt;
    @Column(name = "duration_ms")
    private Long durationMs;

    protected Execution() { }

    public Execution(Long workflowId, Long userId, Long eventId, String definitionJson, String contextJson) {
        this.workflowId = workflowId;
        this.userId = userId;
        this.eventId = eventId;
        this.definitionJson = definitionJson;
        this.contextJson = contextJson;
        this.status = ExecutionStatus.PENDING;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getWorkflowId() { return workflowId; }
    public Long getUserId() { return userId; }
    public ExecutionStatus getStatus() { return status; }
    public String getDefinitionJson() { return definitionJson; }
    public String getContextJson() { return contextJson; }
    public int getNextStepIndex() { return nextStepIndex; }
    public int getRetryCount() { return retryCount; }
    public String getErrorMessage() { return errorMessage; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getFinishedAt() { return finishedAt; }
    public Long getDurationMs() { return durationMs; }
}
