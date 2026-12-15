package com.nexus.notification;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    boolean existsByExecutionIdAndStepNo(Long executionId, int stepNo);
    List<Notification> findTop100ByUserIdOrderByIdDesc(Long userId);
    Optional<Notification> findByIdAndUserId(Long id, Long userId);
}
