package com.backend.kvitt.events;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReceiptEvent {

    private String eventId;
    private String eventType;
    private LocalDateTime occurredAt;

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