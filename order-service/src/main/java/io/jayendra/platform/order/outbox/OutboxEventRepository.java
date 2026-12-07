
package io.jayendra.platform.order.outbox;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;

public interface OutboxEventRepository
        extends JpaRepository<OutboxEvent, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT e FROM OutboxEvent e
        WHERE e.status = :status
          AND e.nextAttemptAt <= :now
        ORDER BY e.createdAt ASC
        """)
    List<OutboxEvent> findPendingEvents(
            @Param("status") String status,
            @Param("now") Instant now,
            org.springframework.data.domain.Pageable pageable
    );
}
