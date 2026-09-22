package com.backend.receiptservice.events;

import com.backend.kvitt.events.KvittTopics;
import com.backend.kvitt.events.ReceiptEvent;
import com.backend.kvitt.events.ReceiptEventTypes;
import com.backend.receiptservice.receipt.Receipt;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Component
@Profile("kafka")
@RequiredArgsConstructor
public class ReceiptEventProducer implements EventSender {

    private static final String TOPIC = KvittTopics.RECEIPT_EVENTS;

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Override
    public void publishReceiptCreated(Receipt receipt) {
        ReceiptEvent event = buildBaseEvent(receipt, ReceiptEventTypes.CREATED);
        sendEvent(receipt.getId(), event);
    }

    @Override
    public void publishReceiptUpdated(Receipt receipt) {
        ReceiptEvent event = buildBaseEvent(receipt, ReceiptEventTypes.UPDATED);
        sendEvent(receipt.getId(), event);
    }

    @Override
    public void publishReceiptDeleted(Long receiptId, Long userId) {
        ReceiptEvent event = ReceiptEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType(ReceiptEventTypes.DELETED)
                .occurredAt(LocalDateTime.now())
                .receiptId(receiptId)
                .userId(userId)
                .build();

        sendEvent(receiptId, event);
    }

    private ReceiptEvent buildBaseEvent(Receipt receipt, String eventType) {
        return ReceiptEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType(eventType)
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
                        ))
                        .collect(Collectors.toList()))
                .build();
    }

    private void sendEvent(Long key, ReceiptEvent event) {

        kafkaTemplate
                .send(TOPIC, String.valueOf(key), event)
                .whenComplete((result, exception) -> {

                    if (exception != null) {
                        log.error(
                                "Failed to publish event '{}' with ID: {}",
                                event.getEventType(),
                                event.getEventId(),
                                exception
                        );
                        return;
                    }

                    log.info(
                            "Published event '{}' with ID: {} to Kafka partition {} offset {}",
                            event.getEventType(),
                            event.getEventId(),
                            result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset()
                    );
                });
    }
}