package com.backend.receiptservice.scan;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReceiptScanRepository extends JpaRepository<ReceiptScan, String> {

    Optional<ReceiptScan> findByIdAndUserId(String id, Long userId);

    /**
     * Locks the row, so concurrent submit/discard/retry calls for one scan run one at a time.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM ReceiptScan s WHERE s.id = :id AND s.userId = :userId")
    Optional<ReceiptScan> findByIdAndUserIdForUpdate(
            @Param("id") String id,
            @Param("userId") Long userId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM ReceiptScan s WHERE s.id = :id")
    Optional<ReceiptScan> findByIdForUpdate(@Param("id") String id);

    List<ReceiptScan> findByUserIdAndStatusInOrderByCreatedAtDesc(
            Long userId,
            Collection<ScanStatus> statuses
    );

    /**
     * Moves a QUEUED scan to PROCESSING. Returns 0 if another worker (or another instance)
     * got there first, which makes dispatching the same scan twice harmless.
     */
    @Modifying
    @Query("""
            UPDATE ReceiptScan s
            SET s.status = :processing,
                s.attempts = s.attempts + 1,
                s.processingStartedAt = :now,
                s.updatedAt = :now,
                s.version = s.version + 1
            WHERE s.id = :id AND s.status = :queued
            """)
    int claim(
            @Param("id") String id,
            @Param("queued") ScanStatus queued,
            @Param("processing") ScanStatus processing,
            @Param("now") LocalDateTime now
    );

    @Modifying
    @Query("""
            UPDATE ReceiptScan s
            SET s.status = :queued,
                s.updatedAt = :now,
                s.version = s.version + 1
            WHERE s.id = :id AND s.status = :processing AND s.processingStartedAt = :startedAt
            """)
    int requeue(
            @Param("id") String id,
            @Param("startedAt") LocalDateTime startedAt,
            @Param("processing") ScanStatus processing,
            @Param("queued") ScanStatus queued,
            @Param("now") LocalDateTime now
    );

    @Query("SELECT s.id FROM ReceiptScan s WHERE s.status = :status AND s.updatedAt < :before ORDER BY s.updatedAt")
    List<String> findIdsByStatusUpdatedBefore(
            @Param("status") ScanStatus status,
            @Param("before") LocalDateTime before,
            Pageable pageable
    );

    List<ReceiptScan> findByStatusAndProcessingStartedAtBefore(
            ScanStatus status,
            LocalDateTime before
    );
}
