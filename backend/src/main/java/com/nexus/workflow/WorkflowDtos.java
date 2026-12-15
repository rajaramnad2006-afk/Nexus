package com.nexus.workflow;

import com.nexus.core.WorkflowDefinition;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class WorkflowDtos {
    private WorkflowDtos() { }

    /** definition may be omitted: it is then generated from the instruction. */
    public record WorkflowRequest(@NotBlank @Size(max = 150) String name,
                                  @Size(max = 500) String description,
                                  @NotBlank @Size(max = 2000) String instruction,
                                  @NotNull EventType triggerEvent,
                                  WorkflowDefinition definition) { }

    public record WorkflowResponse(Long id, String name, String description, String instruction,
                                   EventType triggerEvent, WorkflowStatus status,
                                   WorkflowDefinition definition, Instant createdAt) {
        static WorkflowResponse of(Workflow w) {
            return new WorkflowResponse(w.getId(), w.getName(), w.getDescription(), w.getInstruction(),
                    w.getTriggerEvent(), w.getStatus(), w.definition(), w.getCreatedAt());
        }
    }
}
