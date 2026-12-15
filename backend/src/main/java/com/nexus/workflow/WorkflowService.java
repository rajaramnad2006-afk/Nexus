package com.nexus.workflow;

import com.nexus.ai.PlannerAgent;
import com.nexus.common.ApiException;
import com.nexus.core.DefinitionValidator;
import com.nexus.core.WorkflowDefinition;
import com.nexus.workflow.WorkflowDtos.WorkflowRequest;
import com.nexus.workflow.WorkflowDtos.WorkflowResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class WorkflowService {
    private final WorkflowRepository workflows;
    private final PlannerAgent planner;

    public WorkflowService(WorkflowRepository workflows, PlannerAgent planner) {
        this.workflows = workflows;
        this.planner = planner;
    }

    public WorkflowResponse create(Long userId, WorkflowRequest request) {
        Workflow workflow = new Workflow(userId);
        apply(workflow, request);
        return WorkflowResponse.of(workflows.save(workflow));
    }

    public WorkflowResponse update(Long userId, Long id, WorkflowRequest request) {
        Workflow workflow = owned(userId, id);
        apply(workflow, request);
        return WorkflowResponse.of(workflow);
    }

    @Transactional(readOnly = true)
    public List<WorkflowResponse> list(Long userId) {
        return workflows.findByUserIdAndDeletedFalseOrderByIdDesc(userId).stream().map(WorkflowResponse::of).toList();
    }

    @Transactional(readOnly = true)
    public WorkflowResponse get(Long userId, Long id) {
        return WorkflowResponse.of(owned(userId, id));
    }

    public WorkflowResponse setStatus(Long userId, Long id, WorkflowStatus status) {
        Workflow workflow = owned(userId, id);
        workflow.setStatus(status);
        return WorkflowResponse.of(workflow);
    }

    public void delete(Long userId, Long id) {
        owned(userId, id).delete();   // soft delete keeps the execution history
    }

    /** Another user's workflow looks exactly like a missing one. */
    public Workflow owned(Long userId, Long id) {
        return workflows.findByIdAndUserIdAndDeletedFalse(id, userId)
                .orElseThrow(() -> ApiException.notFound("Workflow"));
    }

    private void apply(Workflow workflow, WorkflowRequest request) {
        WorkflowDefinition definition = request.definition() != null
                ? request.definition()
                : planner.plan(request.instruction());
        DefinitionValidator.validate(definition);
        workflow.update(request.name(), request.description(), request.instruction(),
                request.triggerEvent(), definition);
    }
}
