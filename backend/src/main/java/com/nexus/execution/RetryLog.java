package com.nexus.execution;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "retry_logs")
public class RetryLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "execution_id")
    private Long executionId;
    @Column(name = "step_no")
    private int stepNo;
    private int attempt;
    @Column(name = "delay_ms")
    private long delayMs;
    private String error;
    @Column(name = "created_at")
    private Instant createdAt;

    protected RetryLog() { }

    RetryLog(Long executionId, int stepNo, int attempt, long delayMs, String error) {
        this.executionId = executionId;
        this.stepNo = stepNo;
        this.attempt = attempt;
        this.delayMs = delayMs;
        this.error = Text.limit(error);
        this.createdAt = Instant.now();
    }

    public int getStepNo() { return stepNo; }
    public int getAttempt() { return attempt; }
    public long getDelayMs() { return delayMs; }
    public String getError() { return error; }
    public Instant getCreatedAt() { return createdAt; }
}
