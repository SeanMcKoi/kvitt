package com.backend.notificationservice;

import com.backend.kvitt.events.ReceiptScanEvent;
import com.backend.kvitt.events.ReceiptScanEventTypes;
import com.backend.notificationservice.events.ReceiptScanEventConsumer;
import com.backend.notificationservice.notification.Notification;
import com.backend.notificationservice.notification.NotificationRepository;
import com.backend.notificationservice.notification.NotificationResponse;
import com.backend.notificationservice.notification.NotificationService;
import com.backend.notificationservice.notification.NotificationType;
import com.backend.notificationservice.notification.NotificationsChanged;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NotificationServiceTests {

    private static final LocalDateTime T0 = LocalDateTime.of(2026, 10, 20, 12, 0);

    private final NotificationRepository notificationRepository =
            mock(NotificationRepository.class);

    private final ApplicationEventPublisher eventPublisher =
            mock(ApplicationEventPublisher.class);

    private final NotificationService notificationService =
            new NotificationService(notificationRepository, eventPublisher);

    private final ReceiptScanEventConsumer consumer =
            new ReceiptScanEventConsumer(notificationService);

    private static ReceiptScanEvent event(String type, LocalDateTime occurredAt) {
        return ReceiptScanEvent.builder()
                .eventType(type)
                .occurredAt(occurredAt)
                .scanId("scan-1")
                .userId(1L)
                .build();
    }

    private Notification saved() {
        ArgumentCaptor<Notification> captor =
                ArgumentCaptor.forClass(Notification.class);

        verify(notificationRepository).save(captor.capture());

        return captor.getValue();
    }

    private Notification existing(NotificationType type, LocalDateTime lastEventAt) {
        Notification notification = new Notification();
        notification.setUserId(1L);
        notification.setScanId("scan-1");
        notification.setType(type);
        notification.setTitle("title");
        notification.setRead(true);
        notification.setLastEventAt(lastEventAt);

        when(notificationRepository.findByScanId("scan-1"))
                .thenReturn(Optional.of(notification));

        return notification;
    }

    @Test
    void completedScanRaisesReadyNotification() {
        ReceiptScanEvent event = event(ReceiptScanEventTypes.COMPLETED, T0);
        event.setStoreName("REMA 1000");
        event.setItemCount(2);
        event.setTotalAmount(new BigDecimal("59.8"));

        consumer.consume(event);

        Notification notification = saved();

        assertEquals(NotificationType.RECEIPT_READY, notification.getType());
        assertEquals("scan-1", notification.getScanId());
        assertEquals(1L, notification.getUserId());
        assertFalse(notification.isRead());
        assertFalse(notification.isResolved());
        assertEquals(T0, notification.getLastEventAt());
        assertEquals(
                "Your receipt from REMA 1000 has been scanned (2 items, 59.80 kr). Check it before it's saved.",
                notification.getMessage()
        );
        assertEquals("scan-1", NotificationResponse.from(notification).scanId());
        verify(eventPublisher).publishEvent(new NotificationsChanged(1L));
    }

    @Test
    void completedScanWithoutItemsAsksUserToFillThemIn() {
        ReceiptScanEvent event = event(ReceiptScanEventTypes.COMPLETED, T0);
        event.setStoreName("Ukjent Butikk");
        event.setItemCount(0);

        consumer.consume(event);

        assertTrue(saved().getMessage().contains("couldn't find any items"));
    }

    @Test
    void failedScanRaisesFailedNotification() {
        ReceiptScanEvent event = event(ReceiptScanEventTypes.FAILED, T0);
        event.setErrorMessage("We couldn't read any text on the receipt.");

        consumer.consume(event);

        Notification notification = saved();

        assertEquals(NotificationType.RECEIPT_SCAN_FAILED, notification.getType());
        assertEquals("We couldn't read any text on the receipt.", notification.getMessage());
    }

    @Test
    void duplicateEventIsIgnored() {
        existing(NotificationType.RECEIPT_READY, T0);

        consumer.consume(event(ReceiptScanEventTypes.COMPLETED, T0));

        verify(notificationRepository, never()).save(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void duplicateIsIgnoredAfterRoundTripThroughDatabasePrecision() {
        LocalDateTime withNanos = LocalDateTime.of(2026, 10, 20, 12, 0, 0, 123_456_789);

        // Postgres keeps microseconds, so this is what lastEventAt reads back as
        existing(NotificationType.RECEIPT_READY, LocalDateTime.of(2026, 10, 20, 12, 0, 0, 123_456_000));

        consumer.consume(event(ReceiptScanEventTypes.COMPLETED, withNanos));

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void submittedScanResolvesNotification() {
        Notification notification = existing(NotificationType.RECEIPT_READY, T0);

        consumer.consume(event(ReceiptScanEventTypes.SUBMITTED, T0.plusMinutes(1)));

        assertTrue(notification.isResolved());
        assertEquals(T0.plusMinutes(1), notification.getLastEventAt());
    }

    @Test
    void redeliveredCompletedEventDoesNotReviveResolvedNotification() {
        Notification notification = existing(NotificationType.RECEIPT_READY, T0.plusMinutes(1));
        notification.setResolved(true);

        consumer.consume(event(ReceiptScanEventTypes.COMPLETED, T0));

        assertTrue(notification.isResolved());
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void retriedScanThatCompletesTurnsFailedIntoReady() {
        Notification notification = existing(NotificationType.RECEIPT_SCAN_FAILED, T0);

        consumer.consume(event(ReceiptScanEventTypes.RETRIED, T0.plusMinutes(1)));
        assertTrue(notification.isResolved());

        consumer.consume(event(ReceiptScanEventTypes.COMPLETED, T0.plusMinutes(2)));

        assertEquals(NotificationType.RECEIPT_READY, notification.getType());
        assertFalse(notification.isResolved());
        assertFalse(notification.isRead());
    }

    @Test
    void discardBeforeAnyNotificationIsIgnored() {
        when(notificationRepository.findByScanId("scan-1")).thenReturn(Optional.empty());

        consumer.consume(event(ReceiptScanEventTypes.DISCARDED, T0));

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void eventWithoutUserIsIgnored() {
        consumer.consume(ReceiptScanEvent.builder()
                .eventType(ReceiptScanEventTypes.COMPLETED)
                .scanId("scan-1")
                .build());

        verifyNoInteractions(notificationRepository);
    }

    @Test
    void markAsReadRejectsOtherUsersNotification() {
        when(notificationRepository.findByIdAndUserIdAndResolvedFalse(10L, 2L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResponseStatusException.class,
                () -> notificationService.markAsRead(10L, 2L)
        );
    }

    @Test
    void dismissHidesNotification() {
        Notification notification = new Notification();
        notification.setType(NotificationType.RECEIPT_SCAN_FAILED);

        when(notificationRepository.findByIdAndUserIdAndResolvedFalse(10L, 1L))
                .thenReturn(Optional.of(notification));

        notificationService.dismiss(10L, 1L);

        assertTrue(notification.isResolved());
    }
}
