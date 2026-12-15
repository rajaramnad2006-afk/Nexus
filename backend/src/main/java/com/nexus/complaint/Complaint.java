package com.nexus.complaint;

import com.nexus.core.Category;
import com.nexus.core.Department;
import com.nexus.core.ExecutionContext;
import com.nexus.core.Priority;
import com.nexus.core.Sentiment;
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
@Table(name = "complaints")
public class Complaint {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "user_id")
    private Long userId;
    @Column(name = "execution_id")
    private Long executionId;
    @Column(name = "customer_id")
    private Long customerId;
    private String message;
    @Enumerated(EnumType.STRING)
    private Category category;
    @Enumerated(EnumType.STRING)
    private Priority priority;
    @Enumerated(EnumType.STRING)
    private Sentiment sentiment;
    @Enumerated(EnumType.STRING)
    private Department department;
    @Column(name = "created_at")
    private Instant createdAt;

    protected Complaint() { }

    public Complaint(Long userId, Long executionId, ExecutionContext context) {
        this.userId = userId;
        this.executionId = executionId;
        this.customerId = context.customerId();
        this.message = context.message();
        if (context.analysis() != null) {
            this.category = context.analysis().category();
            this.priority = context.analysis().priority();
            this.sentiment = context.analysis().sentiment();
            this.department = context.analysis().department();
        }
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getExecutionId() { return executionId; }
    public Long getCustomerId() { return customerId; }
    public String getMessage() { return message; }
    public Category getCategory() { return category; }
    public Priority getPriority() { return priority; }
    public Sentiment getSentiment() { return sentiment; }
    public Department getDepartment() { return department; }
    public Instant getCreatedAt() { return createdAt; }
}
