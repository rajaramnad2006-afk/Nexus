package com.nexus.workflow;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WorkflowRepository extends JpaRepository<Workflow, Long> {
    List<Workflow> findByUserIdAndDeletedFalseOrderByIdDesc(Long userId);
    Optional<Workflow> findByIdAndUserIdAndDeletedFalse(Long id, Long userId);
    List<Workflow> findByUserIdAndTriggerEventAndStatusAndDeletedFalse(Long userId, EventType type, WorkflowStatus status);
    long countByUserIdAndDeletedFalse(Long userId);
    long countByUserIdAndStatusAndDeletedFalse(Long userId, WorkflowStatus status);
}
