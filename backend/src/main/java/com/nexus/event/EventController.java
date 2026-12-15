package com.nexus.event;

import com.nexus.event.EventService.EventResult;
import com.nexus.workflow.EventType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/events")
public class EventController {
    public record EventRequest(@NotNull EventType eventType, @NotBlank @Size(max = 4000) String message,
                               Long customerId, @Size(max = 100) String idempotencyKey) { }

    private final EventService service;

    public EventController(EventService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    EventResult receive(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody EventRequest r) {
        return service.receive(Long.valueOf(jwt.getSubject()), r.eventType(), r.message(),
                r.customerId(), r.idempotencyKey());
    }

    @GetMapping
    List<Event> list(@AuthenticationPrincipal Jwt jwt) {
        return service.list(Long.valueOf(jwt.getSubject()));
    }

    @GetMapping("/{id}")
    Event get(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id) {
        return service.get(Long.valueOf(jwt.getSubject()), id);
    }
}
