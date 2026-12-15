package com.nexus.complaint;

import com.nexus.event.EventService;
import com.nexus.event.EventService.EventResult;
import com.nexus.workflow.EventType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/complaints")
public class ComplaintController {
    public record ComplaintRequest(Long customerId, @NotBlank @Size(max = 4000) String message) { }

    private final EventService events;
    private final ComplaintRepository complaints;

    public ComplaintController(EventService events, ComplaintRepository complaints) {
        this.events = events;
        this.complaints = complaints;
    }

    /** A complaint is just a COMPLAINT_RECEIVED event. */
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    EventResult submit(@AuthenticationPrincipal Jwt jwt,
                       @RequestHeader(name = "Idempotency-Key", required = false) String key,
                       @Valid @RequestBody ComplaintRequest request) {
        return events.receive(Long.valueOf(jwt.getSubject()), EventType.COMPLAINT_RECEIVED,
                request.message(), request.customerId(), key);
    }

    @GetMapping
    List<Complaint> list(@AuthenticationPrincipal Jwt jwt) {
        return complaints.findTop100ByUserIdOrderByIdDesc(Long.valueOf(jwt.getSubject()));
    }
}
