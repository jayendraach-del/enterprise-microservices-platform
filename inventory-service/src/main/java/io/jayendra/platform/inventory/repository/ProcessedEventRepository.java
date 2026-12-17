package io.jayendra.platform.inventory.repository;

import io.jayendra.platform.inventory.domain.ProcessedEvent;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, UUID> {
    @Modifying
    @Query(value = """
        INSERT INTO processed_events (event_id, event_type, processed_at)
        VALUES (:eventId, 'OrderCreatedEvent', CURRENT_TIMESTAMP)
        ON CONFLICT (event_id) DO NOTHING
        """, nativeQuery = true)
    int claim(@Param("eventId") UUID eventId);
}
