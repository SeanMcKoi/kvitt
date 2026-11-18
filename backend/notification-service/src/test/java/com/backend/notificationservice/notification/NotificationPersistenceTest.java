package com.backend.notificationservice.notification;

import com.backend.kvitt.events.ReceiptScanEvent;
import com.backend.kvitt.events.ReceiptScanEventTypes;
import com.backend.notificationservice.support.ServiceTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@ServiceTest
class NotificationPersistenceTest {

    private static final long USER = 7L;

    @Autowired
    private NotificationService notificationService;

    @Test
    void scanLifecycleIsStoredAndOnlyShownToItsOwner() {
        notificationService.applyScanEvent(event(ReceiptScanEventTypes.COMPLETED, 1));

        assertThat(notificationService.getNotifications(USER)).singleElement().satisfies(notification -> {
            assertThat(notification.scanId()).isEqualTo("scan-db-1");
            assertThat(notification.read()).isFalse();
        });
        assertThat(notificationService.getNotifications(USER + 1)).isEmpty();

        Long id = notificationService.getNotifications(USER).getFirst().id();
        notificationService.markAsRead(id, USER);

        assertThat(notificationService.getNotifications(USER).getFirst().read()).isTrue();

        notificationService.applyScanEvent(event(ReceiptScanEventTypes.SUBMITTED, 2));

        assertThat(notificationService.getNotifications(USER)).isEmpty();
    }

    private static ReceiptScanEvent event(String type, long version) {
        return ReceiptScanEvent.builder()
                .eventType(type)
                .occurredAt(LocalDateTime.of(2026, 11, 1, 12, 0))
                .scanVersion(version)
                .scanId("scan-db-1")
                .userId(USER)
                .storeName("KIWI")
                .itemCount(3)
                .totalAmount(new BigDecimal("98.70"))
                .build();
    }
}
