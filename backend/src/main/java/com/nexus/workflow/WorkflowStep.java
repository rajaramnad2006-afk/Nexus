package com.nexus.workflow;

import com.nexus.core.Condition;
import com.nexus.core.StepDefinition;
import com.nexus.core.StepType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "workflow_steps")
public class WorkflowStep {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    @JoinColumn(name = "workflow_id")
    private Workflow workflow;
    @Column(name = "step_no")
    private int stepNo;
    @Enumerated(EnumType.STRING)
    @Column(name = "step_type")
    private StepType type;
    @Enumerated(EnumType.STRING)
    @Column(name = "condition_type")
    private Condition condition;

    protected WorkflowStep() { }

    WorkflowStep(Workflow workflow, StepDefinition d) {
        this.workflow = workflow;
        this.stepNo = d.step();
        this.type = d.type();
        this.condition = d.condition();
    }

    StepDefinition toDefinition() {
        return new StepDefinition(stepNo, type, condition);
    }
}
