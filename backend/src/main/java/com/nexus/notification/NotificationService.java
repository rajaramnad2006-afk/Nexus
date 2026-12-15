package com.nexus.notification;

import com.nexus.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.Map;

/** Dashboard notification + live push + optional email (only when SMTP is configured). */
@Service
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notifications;
    private final LiveUpdates live;
    private final ObjectProvider<JavaMailSender> mail;
    private final UserRepository users;
    private final String from;

    public NotificationService(NotificationRepository notifications, LiveUpdates live,
                               ObjectProvider<JavaMailSender> mail, UserRepository users,
                               @Value("${nexus.mail.from}") String from) {
        this.notifications = notifications;
        this.live = live;
        this.mail = mail;
        this.users = users;
        this.from = from;
    }

    public void send(Long userId, Long executionId, int stepNo, String message) {
        if (notifications.existsByExecutionIdAndStepNo(executionId, stepNo)) return;   // already sent
        sendEmail(userId, message);   // first, so a mail failure is retried before anything is recorded
        Notification saved = notifications.save(new Notification(userId, executionId, stepNo, message));
        live.send(userId, Map.of("type", "notification", "id", saved.getId(), "message", message));
    }

    private void sendEmail(Long userId, String message) {
        JavaMailSender sender = mail.getIfAvailable();
        if (sender == null) {
            log.debug("SMTP not configured, email skipped");
            return;
        }
        users.findById(userId).ifPresent(user -> {
            SimpleMailMessage email = new SimpleMailMessage();
            email.setFrom(from);
            email.setTo(user.getEmail());
            email.setSubject("NEXUS notification");
            email.setText(message);
            sender.send(email);
        });
    }
}
