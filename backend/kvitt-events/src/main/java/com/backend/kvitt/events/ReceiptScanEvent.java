package com.backend.kvitt.events;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A change in a receipt scan's lifecycle. receipt-service owns the scan and its parsed draft;
 * the event only carries the scan id plus a short summary (store, item count, total) that
 * consumers can show without calling receipt-service. Events are keyed by scan id, so all
 * events for one scan arrive in order; scanVersion identifies redelivered ones.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReceiptScanEvent {

    private String eventId;
    private String eventType;
    private LocalDateTime occurredAt;

    private String scanId;
    private Long scanVersion;
    private Long userId;
    private String fileName;

    private String storeName;
    private Integer itemCount;
    private BigDecimal totalAmount;

    private String errorMessage;
}
