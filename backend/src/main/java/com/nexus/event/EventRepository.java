package com.nexus.event;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EventRepository extends JpaRepository<Event, Long> {
    Optional<Event> findByUserIdAndIdempotencyKey(Long userId, String key);
    Optional<Event> findByIdAndUserId(Long id, Long userId);
    List<Event> findTop100ByUserIdOrderByIdDesc(Long userId);
}
