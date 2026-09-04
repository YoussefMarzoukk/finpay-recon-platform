package org.fintech.finpay.ledger.repo;

import org.fintech.finpay.ledger.domain.ProcessedEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.UUID;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEventEntity, UUID> {

    @Modifying
    @Query(value = """
            INSERT INTO processed_events (
                event_id,
                consumer_name,
                event_type,
                processed_at
            )
            VALUES (
                :eventId,
                :consumerName,
                :eventType,
                :processedAt
            )
            ON CONFLICT (event_id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(
            @Param("eventId") UUID eventId,
            @Param("consumerName") String consumerName,
            @Param("eventType") String eventType,
            @Param("processedAt") Instant processedAt
    );
}
