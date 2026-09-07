package com.backend.receiptservice.events;

import com.backend.receiptservice.receipt.Receipt;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReceiptEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private static final String TOPIC = "receipt-events";

    public void publishReceiptCreated(Receipt receipt) {
        ReceiptEvent event = buildBaseEvent(receipt, "ReceiptCreated");
        sendEvent(receipt.getId(), event);
    }

    public void publishReceiptDeleted(Long receiptId, Long userId) {
        ReceiptEvent event = ReceiptEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("ReceiptDeleted")
                .occurredAt(LocalDateTime.now())
                .receiptId(receiptId)
                .userId(userId)
                .build();
        sendEvent(receiptId, event);
    }

    private void sendEvent(Long key, ReceiptEvent event) {
        // Using receiptId as the Kafka partition key ensures sequential ordering per receipt
        kafkaTemplate.send(TOPIC, String.valueOf(key), event);
        log.info("Successfully published event '{}' with ID: {} to Kafka", event.getEventType(), event.getEventId());
    }

    private ReceiptEvent buildBaseEvent(Receipt receipt, String type) {
        return ReceiptEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType(type)
                .occurredAt(LocalDateTime.now())
                .receiptId(receipt.getId())
                .userId(receipt.getUserId())
                .storeName(receipt.getStoreName())
                .receiptDate(receipt.getReceiptDate())
                .totalAmount(receipt.getTotalAmount())
                .items(receipt.getItems().stream()
                        .map(item -> new ReceiptEvent.EventItem(
                                item.getName(),
                                item.getQuantity(),
                                item.getPrice(),
                                item.getCategory()
                        )).collect(Collectors.toList()))
                .build();
    }
}
