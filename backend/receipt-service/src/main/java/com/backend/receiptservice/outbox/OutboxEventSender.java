package com.backend.receiptservice.outbox;

import com.backend.kvitt.events.KvittTopics;
import com.backend.kvitt.events.ReceiptEvent;
import com.backend.kvitt.events.ReceiptEventTypes;
import com.backend.kvitt.events.ReceiptScanEvent;
import com.backend.kvitt.events.ReceiptScanRequest;
import com.backend.receiptservice.events.EventSender;
import com.backend.receiptservice.receipt.Receipt;
import com.backend.receiptservice.scan.ReceiptScan;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Writes events to the outbox table instead of sending them to Kafka directly. Every method
 * must run inside the transaction that makes the change the event describes (enforced with
 * MANDATORY), so the event is stored if and only if the change is committed. OutboxRelay
 * publishes the stored events.
 */
@Component
@Profile("kafka")
@Transactional(propagation = Propagation.MANDATORY)
public class OutboxEventSender implements EventSender {

    private final OutboxEventRepository outboxEventRepository;
    private final JsonMapper jsonMapper;

    public OutboxEventSender(
            OutboxEventRepository outboxEventRepository,
            JsonMapper jsonMapper
    ) {
        this.outboxEventRepository = outboxEventRepository;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void publishReceiptCreated(Receipt receipt) {
        ReceiptEvent event = buildReceiptEvent(receipt, ReceiptEventTypes.CREATED);
        store(KvittTopics.RECEIPT_EVENTS, String.valueOf(receipt.getId()), event.getEventType(), event);
    }

    @Override
    public void publishReceiptUpdated(Receipt receipt) {
        ReceiptEvent event = buildReceiptEvent(receipt, ReceiptEventTypes.UPDATED);
        store(KvittTopics.RECEIPT_EVENTS, String.valueOf(receipt.getId()), event.getEventType(), event);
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

        store(KvittTopics.RECEIPT_EVENTS, String.valueOf(receiptId), event.getEventType(), event);
    }

    @Override
    public void publishReceiptScanEvent(ReceiptScan scan, String eventType) {
        ReceiptScanEvent event = ReceiptScanEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType(eventType)
                .occurredAt(LocalDateTime.now())
                .scanId(scan.getId())
                .scanVersion(scan.getVersion())
                .userId(scan.getUserId())
                .fileName(scan.getFileName())
                .storeName(scan.getStoreName())
                .itemCount(scan.getDraftItems().size())
                .totalAmount(scan.getTotalAmount())
                .errorMessage(scan.getErrorMessage())
                .build();

        store(KvittTopics.RECEIPT_SCAN_EVENTS, scan.getId(), eventType, event);
    }

    @Override
    public void requestReceiptScan(String scanId, Long userId) {
        ReceiptScanRequest request = ReceiptScanRequest.builder()
                .scanId(scanId)
                .userId(userId)
                .requestedAt(LocalDateTime.now())
                .build();

        store(KvittTopics.RECEIPT_SCAN_REQUESTS, scanId, "ReceiptScanRequested", request);
    }

    private void store(String topic, String key, String eventType, Object event) {
        outboxEventRepository.save(new OutboxEvent(
                topic,
                key,
                eventType,
                jsonMapper.writeValueAsString(event)
        ));
    }

    private ReceiptEvent buildReceiptEvent(Receipt receipt, String eventType) {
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
}
