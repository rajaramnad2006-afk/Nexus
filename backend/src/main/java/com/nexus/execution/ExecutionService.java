package com.nexus.execution;

import com.nexus.common.ApiException;
import com.nexus.core.DefinitionValidator;
import com.nexus.core.ExecutionContext;
import com.nexus.execution.ExecutionDtos.ExecutionDetail;
import com.nexus.execution.ExecutionDtos.ExecutionResponse;
import com.nexus.workflow.Workflow;
import com.nexus.workflow.WorkflowService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class ExecutionService {
    private final ExecutionRepository executions;
    private final ExecutionLogRepository logs;
    private final RetryLogRepository retries;
    private final WorkflowService workflows;
    private final ApplicationEventPublisher publisher;
    private final JsonMapper json;

    public ExecutionService(ExecutionRepository executions, ExecutionLogRepository logs, RetryLogRepository retries,
                            WorkflowService workflows, ApplicationEventPublisher publisher, JsonMapper json) {
        this.executions = executions;
        this.logs = logs;
        this.retries = retries;
        this.workflows = workflows;
        this.publisher = publisher;
        this.json = json;
    }

    /** Creates a PENDING run. It starts only after this transaction commits. */
    public ExecutionResponse start(Workflow workflow, Long eventId, ExecutionContext context) {
        var definition = workflow.definition();
        DefinitionValidator.validate(definition);
        Execution execution = executions.save(new Execution(workflow.getId(), workflow.getUserId(), eventId,
                json.writeValueAsString(definition), json.writeValueAsString(context)));
        publisher.publishEvent(new ExecutionRequested(execution.getId()));
        return ExecutionResponse.of(execution);
    }

    public ExecutionResponse startManually(Long userId, Long workflowId, ExecutionContext context) {
        return start(workflows.owned(userId, workflowId), null, context);
    }

    @Transactional(readOnly = true)
    public List<ExecutionResponse> list(Long userId, Long workflowId) {
        var page = PageRequest.of(0, 100);
        var found = workflowId == null
                ? executions.findByUserIdOrderByIdDesc(userId, page)
                : executions.findByUserIdAndWorkflowIdOrderByIdDesc(userId, workflowId, page);
        return found.stream().map(ExecutionResponse::of).toList();
    }

    @Transactional(readOnly = true)
    public ExecutionDetail detail(Long userId, Long id) {
        Execution execution = owned(userId, id);
        return new ExecutionDetail(ExecutionResponse.of(execution),
                logs.findByExecutionIdOrderById(id), retries.findByExecutionIdOrderById(id));
    }

    /** Manual replay: resumes from the step that failed, so finished steps are not repeated. */
    public ExecutionResponse retry(Long userId, Long id) {
        owned(userId, id);
        if (executions.reopen(id) == 0) throw ApiException.conflict("Only a FAILED execution can be retried");
        publisher.publishEvent(new ExecutionRequested(id));
        return ExecutionResponse.of(owned(userId, id));
    }

    public ExecutionResponse cancel(Long userId, Long id) {
        owned(userId, id);
        if (executions.cancel(id, Instant.now()) == 0) {
            throw ApiException.conflict("Only a PENDING or RUNNING execution can be cancelled");
        }
        return ExecutionResponse.of(owned(userId, id));
    }

    public Execution owned(Long userId, Long id) {
        return executions.findByIdAndUserId(id, userId).orElseThrow(() -> ApiException.notFound("Execution"));
    }
}
