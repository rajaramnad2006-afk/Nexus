package com.nexus.event;

import com.nexus.workflow.EventType;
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
@Table(name = "events")
public class Event {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "user_id")
    private Long userId;
    @Enumerated(EnumType.STRING)
    @Column(name = "event_type")
    private EventType eventType;
    private String message;
    @Column(name = "customer_id")
    private Long customerId;
    @Column(name = "idempotency_key")
    private String idempotencyKey;
    @Column(name = "created_at")
    private Instant createdAt;

    protected Event() { }

    Event(Long userId, EventType type, String message, Long customerId, String idempotencyKey) {
        this.userId = userId;
        this.eventType = type;
        this.message = message;
        this.customerId = customerId;
        this.idempotencyKey = idempotencyKey;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public EventType getEventType() { return eventType; }
    public String getMessage() { return message; }
    public Long getCustomerId() { return customerId; }
    public Instant getCreatedAt() { return createdAt; }
}
