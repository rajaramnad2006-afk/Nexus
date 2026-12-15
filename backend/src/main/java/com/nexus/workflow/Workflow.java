package com.nexus.workflow;

import com.nexus.core.WorkflowDefinition;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "workflows")
public class Workflow {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "user_id")
    private Long userId;
    private String name;
    private String description;
    private String instruction;
    @Enumerated(EnumType.STRING)
    @Column(name = "trigger_event")
    private EventType triggerEvent;
    @Enumerated(EnumType.STRING)
    private WorkflowStatus status;
    private boolean deleted;
    @Column(name = "created_at")
    private Instant createdAt;
    @OneToMany(mappedBy = "workflow", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("stepNo")
    private List<WorkflowStep> steps = new ArrayList<>();

    protected Workflow() { }

    public Workflow(Long userId) {
        this.userId = userId;
        this.status = WorkflowStatus.INACTIVE;
        this.createdAt = Instant.now();
    }

    public void update(String name, String description, String instruction, EventType trigger,
                       WorkflowDefinition definition) {
        this.name = name;
        this.description = description;
        this.instruction = instruction;
        this.triggerEvent = trigger;
        steps.clear();
        definition.steps().forEach(d -> steps.add(new WorkflowStep(this, d)));
    }

    public WorkflowDefinition definition() {
        return new WorkflowDefinition(name, steps.stream().map(WorkflowStep::toDefinition).toList());
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getInstruction() { return instruction; }
    public EventType getTriggerEvent() { return triggerEvent; }
    public WorkflowStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setStatus(WorkflowStatus status) { this.status = status; }

    public void delete() {
        this.deleted = true;
        this.status = WorkflowStatus.INACTIVE;
    }
}
