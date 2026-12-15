package com.nexus.execution;

import com.nexus.core.StepType;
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
@Table(name = "execution_logs")
public class ExecutionLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "execution_id")
    private Long executionId;
    @Column(name = "step_no")
    private int stepNo;
    @Enumerated(EnumType.STRING)
    @Column(name = "step_type")
    private StepType stepType;
    private String status;
    private String message;
    @Column(name = "duration_ms")
    private long durationMs;
    @Column(name = "created_at")
    private Instant createdAt;

    protected ExecutionLog() { }

    ExecutionLog(Long executionId, int stepNo, StepType stepType, String status, String message, long durationMs) {
        this.executionId = executionId;
        this.stepNo = stepNo;
        this.stepType = stepType;
        this.status = status;
        this.message = Text.limit(message);
        this.durationMs = durationMs;
        this.createdAt = Instant.now();
    }

    public int getStepNo() { return stepNo; }
    public StepType getStepType() { return stepType; }
    public String getStatus() { return status; }
    public String getMessage() { return message; }
    public long getDurationMs() { return durationMs; }
    public Instant getCreatedAt() { return createdAt; }
}
