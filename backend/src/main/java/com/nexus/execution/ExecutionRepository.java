package com.nexus.execution;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * State changes are single conditional UPDATEs. That makes them safe when two threads race:
 * only one can claim a run, and a cancelled run cannot be overwritten with SUCCESS.
 */
public interface ExecutionRepository extends JpaRepository<Execution, Long> {

    List<Execution> findByUserIdOrderByIdDesc(Long userId, Pageable page);
    List<Execution> findByUserIdAndWorkflowIdOrderByIdDesc(Long userId, Long workflowId, Pageable page);
    Optional<Execution> findByIdAndUserId(Long id, Long userId);
    List<Execution> findByEventIdOrderById(Long eventId);
    List<Execution> findByStatusAndCreatedAtBefore(ExecutionStatus status, Instant before);
    long countByUserIdAndStatus(Long userId, ExecutionStatus status);

    @Query("select avg(e.durationMs) from Execution e where e.userId = :userId and e.durationMs is not null")
    Double averageDuration(@Param("userId") Long userId);

    @Transactional @Modifying(clearAutomatically = true)
    @Query("update Execution e set e.status = com.nexus.execution.ExecutionStatus.RUNNING, e.startedAt = :now "
            + "where e.id = :id and e.status = com.nexus.execution.ExecutionStatus.PENDING")
    int claim(@Param("id") Long id, @Param("now") Instant now);

    @Transactional @Modifying(clearAutomatically = true)
    @Query("update Execution e set e.contextJson = :context, e.nextStepIndex = :next where e.id = :id")
    int saveProgress(@Param("id") Long id, @Param("context") String context, @Param("next") int next);

    @Transactional @Modifying(clearAutomatically = true)
    @Query("update Execution e set e.retryCount = e.retryCount + 1 where e.id = :id")
    int countRetry(@Param("id") Long id);

    @Transactional @Modifying(clearAutomatically = true)
    @Query("update Execution e set e.status = :status, e.errorMessage = :error, e.finishedAt = :now, "
            + "e.durationMs = :duration where e.id = :id and e.status = com.nexus.execution.ExecutionStatus.RUNNING")
    int finish(@Param("id") Long id, @Param("status") ExecutionStatus status, @Param("error") String error,
               @Param("now") Instant now, @Param("duration") Long duration);

    @Transactional @Modifying(clearAutomatically = true)
    @Query("update Execution e set e.status = com.nexus.execution.ExecutionStatus.CANCELLED, e.finishedAt = :now "
            + "where e.id = :id and e.status in (com.nexus.execution.ExecutionStatus.PENDING, "
            + "com.nexus.execution.ExecutionStatus.RUNNING)")
    int cancel(@Param("id") Long id, @Param("now") Instant now);

    @Transactional @Modifying(clearAutomatically = true)
    @Query("update Execution e set e.status = com.nexus.execution.ExecutionStatus.PENDING, e.errorMessage = null, "
            + "e.finishedAt = null, e.durationMs = null "
            + "where e.id = :id and e.status = com.nexus.execution.ExecutionStatus.FAILED")
    int reopen(@Param("id") Long id);

    @Transactional @Modifying(clearAutomatically = true)
    @Query("update Execution e set e.status = com.nexus.execution.ExecutionStatus.FAILED, "
            + "e.errorMessage = 'Interrupted by application restart', e.finishedAt = :now "
            + "where e.status = com.nexus.execution.ExecutionStatus.RUNNING")
    int failInterrupted(@Param("now") Instant now);
}
