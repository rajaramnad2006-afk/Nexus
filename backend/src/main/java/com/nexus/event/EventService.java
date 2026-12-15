package com.nexus.event;

import com.nexus.common.ApiException;
import com.nexus.core.ExecutionContext;
import com.nexus.execution.ExecutionRepository;
import com.nexus.execution.ExecutionService;
import com.nexus.workflow.EventType;
import com.nexus.workflow.WorkflowRepository;
import com.nexus.workflow.WorkflowStatus;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class EventService {
    public record EventResult(Long eventId, boolean duplicate, List<Long> executionIds) { }

    private final EventRepository events;
    private final WorkflowRepository workflows;
    private final ExecutionService executionService;
    private final ExecutionRepository executions;

    public EventService(EventRepository events, WorkflowRepository workflows,
                        ExecutionService executionService, ExecutionRepository executions) {
        this.events = events;
        this.workflows = workflows;
        this.executionService = executionService;
        this.executions = executions;
    }

    /** The same Idempotency-Key never triggers the workflows twice. */
    public EventResult receive(Long userId, EventType type, String message, Long customerId, String key) {
        if (type == EventType.MANUAL) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "MANUAL workflows are started with /execute");
        }
        if (key != null && key.length() > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Idempotency key is too long");
        }
        if (key != null) {
            var existing = events.findByUserIdAndIdempotencyKey(userId, key);
            if (existing.isPresent()) {
                Long eventId = existing.get().getId();
                return new EventResult(eventId, true,
                        executions.findByEventIdOrderById(eventId).stream().map(e -> e.getId()).toList());
            }
        }
        // A concurrent duplicate is stopped by the unique constraint and rolls back.
        Event event = events.saveAndFlush(new Event(userId, type, message, customerId, key));
        var context = new ExecutionContext(message, customerId, null);
        List<Long> started = workflows
                .findByUserIdAndTriggerEventAndStatusAndDeletedFalse(userId, type, WorkflowStatus.ACTIVE)
                .stream()
                .map(w -> executionService.start(w, event.getId(), context).id())
                .toList();
        return new EventResult(event.getId(), false, started);
    }

    @Transactional(readOnly = true)
    public List<Event> list(Long userId) {
        return events.findTop100ByUserIdOrderByIdDesc(userId);
    }

    @Transactional(readOnly = true)
    public Event get(Long userId, Long id) {
        return events.findByIdAndUserId(id, userId).orElseThrow(() -> ApiException.notFound("Event"));
    }
}
