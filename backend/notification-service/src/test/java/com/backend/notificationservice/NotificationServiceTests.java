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

    private static ReceiptScanEvent event(String type, long scanVersion) {
        return ReceiptScanEvent.builder()
                .eventType(type)
                .occurredAt(T0)
                .scanVersion(scanVersion)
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

    private Notification existing(NotificationType type, long lastScanVersion) {
        Notification notification = new Notification();
        notification.setUserId(1L);
        notification.setScanId("scan-1");
        notification.setType(type);
        notification.setTitle("title");
        notification.setRead(true);
        notification.setLastScanVersion(lastScanVersion);

        when(notificationRepository.findByScanId("scan-1"))
                .thenReturn(Optional.of(notification));

        return notification;
    }

    @Test
    void completedScanRaisesReadyNotification() {
        ReceiptScanEvent event = event(ReceiptScanEventTypes.COMPLETED, 1);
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
        assertEquals(1L, notification.getLastScanVersion());
        assertEquals(
                "Your receipt from REMA 1000 has been scanned (2 items, 59.80 kr). Check it before it's saved.",
                notification.getMessage()
        );
        assertEquals("scan-1", NotificationResponse.from(notification).scanId());
        verify(eventPublisher).publishEvent(new NotificationsChanged(1L));
    }

    @Test
    void completedScanWithoutItemsAsksUserToFillThemIn() {
        ReceiptScanEvent event = event(ReceiptScanEventTypes.COMPLETED, 1);
        event.setStoreName("Ukjent Butikk");
        event.setItemCount(0);

        consumer.consume(event);

        assertTrue(saved().getMessage().contains("couldn't find any items"));
    }

    @Test
    void failedScanRaisesFailedNotification() {
        ReceiptScanEvent event = event(ReceiptScanEventTypes.FAILED, 1);
        event.setErrorMessage("We couldn't read any text on the receipt.");

        consumer.consume(event);

        Notification notification = saved();

        assertEquals(NotificationType.RECEIPT_SCAN_FAILED, notification.getType());
        assertEquals("We couldn't read any text on the receipt.", notification.getMessage());
    }

    @Test
    void duplicateEventIsIgnored() {
        existing(NotificationType.RECEIPT_READY, 1);

        consumer.consume(event(ReceiptScanEventTypes.COMPLETED, 1));

        verify(notificationRepository, never()).save(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void newerVersionIsAppliedEvenIfItsClockIsBehind() {
        Notification notification = existing(NotificationType.RECEIPT_READY, 2);

        // Written by another receipt-service instance whose clock runs a minute slow
        ReceiptScanEvent submitted = event(ReceiptScanEventTypes.SUBMITTED, 3);
        submitted.setOccurredAt(T0.minusMinutes(1));

        consumer.consume(submitted);

        assertTrue(notification.isResolved());
        assertEquals(3L, notification.getLastScanVersion());
    }

    @Test
    void submittedScanResolvesNotification() {
        Notification notification = existing(NotificationType.RECEIPT_READY, 1);

        consumer.consume(event(ReceiptScanEventTypes.SUBMITTED, 2));

        assertTrue(notification.isResolved());
        assertEquals(2L, notification.getLastScanVersion());
    }

    @Test
    void redeliveredCompletedEventDoesNotReviveResolvedNotification() {
        Notification notification = existing(NotificationType.RECEIPT_READY, 2);
        notification.setResolved(true);

        consumer.consume(event(ReceiptScanEventTypes.COMPLETED, 1));

        assertTrue(notification.isResolved());
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void retriedScanThatCompletesTurnsFailedIntoReady() {
        Notification notification = existing(NotificationType.RECEIPT_SCAN_FAILED, 1);

        consumer.consume(event(ReceiptScanEventTypes.RETRIED, 2));
        assertTrue(notification.isResolved());

        consumer.consume(event(ReceiptScanEventTypes.COMPLETED, 3));

        assertEquals(NotificationType.RECEIPT_READY, notification.getType());
        assertFalse(notification.isResolved());
        assertFalse(notification.isRead());
    }

    @Test
    void discardBeforeAnyNotificationIsIgnored() {
        when(notificationRepository.findByScanId("scan-1")).thenReturn(Optional.empty());

        consumer.consume(event(ReceiptScanEventTypes.DISCARDED, 1));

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
