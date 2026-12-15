package com.nexus.notification;

import com.nexus.common.ApiException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationRepository notifications;

    public NotificationController(NotificationRepository notifications) { this.notifications = notifications; }

    @GetMapping
    List<Notification> list(@AuthenticationPrincipal Jwt jwt) {
        return notifications.findTop100ByUserIdOrderByIdDesc(Long.valueOf(jwt.getSubject()));
    }

    @PatchMapping("/{id}/read")
    @Transactional
    public Notification read(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id) {
        Notification n = notifications.findByIdAndUserId(id, Long.valueOf(jwt.getSubject()))
                .orElseThrow(() -> ApiException.notFound("Notification"));
        n.markRead();
        return n;
    }
}
