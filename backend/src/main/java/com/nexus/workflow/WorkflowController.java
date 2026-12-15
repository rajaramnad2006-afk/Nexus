package com.nexus.workflow;

import com.nexus.workflow.WorkflowDtos.WorkflowRequest;
import com.nexus.workflow.WorkflowDtos.WorkflowResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/workflows")
public class WorkflowController {
    private final WorkflowService service;

    public WorkflowController(WorkflowService service) { this.service = service; }

    private static Long user(Jwt jwt) { return Long.valueOf(jwt.getSubject()); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    WorkflowResponse create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody WorkflowRequest request) {
        return service.create(user(jwt), request);
    }

    @GetMapping
    List<WorkflowResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return service.list(user(jwt));
    }

    @GetMapping("/{id}")
    WorkflowResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id) {
        return service.get(user(jwt), id);
    }

    @PutMapping("/{id}")
    WorkflowResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id,
                            @Valid @RequestBody WorkflowRequest request) {
        return service.update(user(jwt), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id) {
        service.delete(user(jwt), id);
    }

    @PatchMapping("/{id}/activate")
    WorkflowResponse activate(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id) {
        return service.setStatus(user(jwt), id, WorkflowStatus.ACTIVE);
    }

    @PatchMapping("/{id}/deactivate")
    WorkflowResponse deactivate(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id) {
        return service.setStatus(user(jwt), id, WorkflowStatus.INACTIVE);
    }
}
