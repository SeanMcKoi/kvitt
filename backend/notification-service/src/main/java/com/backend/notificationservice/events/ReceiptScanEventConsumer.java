package com.backend.notificationservice.events;

import com.backend.kvitt.events.KvittTopics;
import com.backend.kvitt.events.ReceiptScanEvent;
import com.backend.notificationservice.notification.NotificationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Profile("kafka")
public class ReceiptScanEventConsumer {

    private final NotificationService notificationService;

    public ReceiptScanEventConsumer(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaListener(
            topics = KvittTopics.RECEIPT_SCAN_EVENTS,
            groupId = "notification-service"
    )
    public void consume(ReceiptScanEvent event) {

        if (event.getEventType() == null
                || event.getUserId() == null
                || event.getScanId() == null) {
            log.warn("Skipping malformed receipt scan event: {}", event);
            return;
        }

        notificationService.applyScanEvent(event);
    }
}
