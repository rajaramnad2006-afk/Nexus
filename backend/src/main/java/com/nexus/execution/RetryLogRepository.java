package com.nexus.execution;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RetryLogRepository extends JpaRepository<RetryLog, Long> {
    List<RetryLog> findByExecutionIdOrderById(Long executionId);
}
