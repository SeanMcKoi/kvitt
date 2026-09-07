package com.backend.receiptservice.events;

import com.backend.receiptservice.receipt.ReceiptItem;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReceiptEvent {
    private String eventId;      // For Idempotency on consumers
    private String eventType;    // "ReceiptCreated", "ReceiptUpdated", "ReceiptDeleted"
    private LocalDateTime occurredAt;

    // Payload details required by Budget and Analytics services
    private Long receiptId;
    private Long userId;
    private String storeName;
    private LocalDate receiptDate;
    private BigDecimal totalAmount;
    private List<EventItem> items;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class EventItem {
        private String name;
        private BigDecimal quantity;
        private BigDecimal price;
        private String category;
    }
}
