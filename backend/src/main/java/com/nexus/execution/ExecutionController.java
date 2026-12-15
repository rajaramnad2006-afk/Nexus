package com.nexus.execution;

import com.nexus.core.ExecutionContext;
import com.nexus.execution.ExecutionDtos.ExecutionDetail;
import com.nexus.execution.ExecutionDtos.ExecutionResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ExecutionController {
    public record ExecuteRequest(@NotBlank @Size(max = 4000) String message, Long customerId) { }

    private final ExecutionService service;
    private final RecoveryAgent recovery;

    public ExecutionController(ExecutionService service, RecoveryAgent recovery) {
        this.service = service;
        this.recovery = recovery;
    }

    private static Long user(Jwt jwt) { return Long.valueOf(jwt.getSubject()); }

    @PostMapping("/workflows/{id}/execute")
    @ResponseStatus(HttpStatus.ACCEPTED)
    ExecutionResponse execute(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id,
                              @Valid @RequestBody ExecuteRequest request) {
        return service.startManually(user(jwt), id,
                new ExecutionContext(request.message(), request.customerId(), null));
    }

    @GetMapping("/executions")
    List<ExecutionResponse> list(@AuthenticationPrincipal Jwt jwt,
                                 @RequestParam(name = "workflowId", required = false) Long workflowId) {
        return service.list(user(jwt), workflowId);
    }

    @GetMapping("/executions/{id}")
    ExecutionDetail detail(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id) {
        return service.detail(user(jwt), id);
    }

    @PostMapping("/executions/{id}/retry")
    ExecutionResponse retry(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id) {
        return service.retry(user(jwt), id);
    }

    @PostMapping("/executions/{id}/cancel")
    ExecutionResponse cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id) {
        return service.cancel(user(jwt), id);
    }

    @GetMapping("/executions/{id}/advice")
    Map<String, String> advice(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id) {
        return Map.of("advice", recovery.advise(service.owned(user(jwt), id)));
    }
}
