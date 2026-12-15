package com.nexus.notification;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "notifications")
public class Notification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "user_id")
    private Long userId;
    @Column(name = "execution_id")
    private Long executionId;
    @Column(name = "step_no")
    private int stepNo;
    private String message;
    @Column(name = "is_read")
    private boolean read;
    @Column(name = "created_at")
    private Instant createdAt;

    protected Notification() { }

    Notification(Long userId, Long executionId, int stepNo, String message) {
        this.userId = userId;
        this.executionId = executionId;
        this.stepNo = stepNo;
        this.message = message;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getExecutionId() { return executionId; }
    public String getMessage() { return message; }
    public boolean isRead() { return read; }
    public Instant getCreatedAt() { return createdAt; }
    public void markRead() { this.read = true; }
}
