package com.nexus.execution;

import com.nexus.core.StepType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ExecutionLogRepository extends JpaRepository<ExecutionLog, Long> {
    List<ExecutionLog> findByExecutionIdOrderById(Long executionId);

    @Query("select count(l) from ExecutionLog l, Execution e where l.executionId = e.id and e.userId = :userId "
            + "and l.stepType in :types and l.status = :status")
    long countSteps(@Param("userId") Long userId, @Param("types") Collection<StepType> types,
                    @Param("status") String status);

    @Query("select avg(l.durationMs) from ExecutionLog l, Execution e where l.executionId = e.id "
            + "and e.userId = :userId and l.stepType in :types and l.status = 'SUCCESS'")
    Double averageStepDuration(@Param("userId") Long userId, @Param("types") Collection<StepType> types);
}
