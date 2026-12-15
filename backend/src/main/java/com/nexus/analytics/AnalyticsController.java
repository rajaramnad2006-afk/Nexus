package com.nexus.analytics;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AnalyticsController {
    private final AnalyticsService service;

    public AnalyticsController(AnalyticsService service) { this.service = service; }

    @GetMapping("/api/analytics")
    AnalyticsService.Summary summary(@AuthenticationPrincipal Jwt jwt) {
        return service.summary(Long.valueOf(jwt.getSubject()));
    }
}
