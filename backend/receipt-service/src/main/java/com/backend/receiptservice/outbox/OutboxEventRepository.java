package com.backend.receiptservice.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    List<OutboxEvent> findTop100ByPublishedAtIsNullAndFailedAtIsNullOrderByIdAsc();

    // Takes a transaction-scoped Postgres advisory lock, so only one relay
    // (across all receipt-service instances) publishes at a time and events keep their order.
    @Query(value = "SELECT pg_try_advisory_xact_lock(724873)", nativeQuery = true)
    boolean tryAcquireRelayLock();

    @Modifying
    @Query("DELETE FROM OutboxEvent e WHERE e.publishedAt < :before")
    int deletePublishedBefore(@Param("before") LocalDateTime before);
}
