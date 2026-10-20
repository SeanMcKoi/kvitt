package com.backend.notificationservice.notification;

import com.backend.kvitt.events.ReceiptScanEvent;
import com.backend.kvitt.events.ReceiptScanEventTypes;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@Slf4j
@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final ApplicationEventPublisher eventPublisher;

    public NotificationService(
            NotificationRepository notificationRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.notificationRepository = notificationRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void applyScanEvent(ReceiptScanEvent event) {
        Notification notification = notificationRepository.findByScanId(event.getScanId())
                .orElse(null);

        if (notification != null && isAlreadyApplied(notification, event)) {
            log.info("Ignoring duplicate event '{}' for scan {}", event.getEventType(), event.getScanId());
            return;
        }

        switch (event.getEventType()) {

            case ReceiptScanEventTypes.COMPLETED:
                notification = raise(notification, event);
                notification.setType(NotificationType.RECEIPT_READY);
                notification.setTitle("Receipt ready to verify");
                notification.setMessage(readyMessage(event));
                break;

            case ReceiptScanEventTypes.FAILED:
                notification = raise(notification, event);
                notification.setType(NotificationType.RECEIPT_SCAN_FAILED);
                notification.setTitle("Receipt scan failed");
                notification.setMessage(
                        event.getErrorMessage() != null
                                ? event.getErrorMessage()
                                : "We couldn't process the receipt image."
                );
                break;

            case ReceiptScanEventTypes.SUBMITTED:
            case ReceiptScanEventTypes.DISCARDED:
            case ReceiptScanEventTypes.RETRIED:
                if (notification == null) {
                    // Nothing was ever shown for this scan (e.g. discarded while queued)
                    return;
                }

                notification.setResolved(true);
                break;

            default:
                return;
        }

        notification.setLastEventAt(eventTime(event));
        notificationRepository.save(notification);

        changed(event.getUserId());

        log.info(
                "Applied '{}' to notification for scan {} (user #{})",
                event.getEventType(),
                event.getScanId(),
                event.getUserId()
        );
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getNotifications(Long userId) {
        return notificationRepository.findTop50ByUserIdAndResolvedFalseOrderByCreatedAtDesc(userId)
                .stream()
                .map(NotificationResponse::from)
                .toList();
    }

    @Transactional
    public NotificationResponse markAsRead(Long id, Long userId) {
        Notification notification = getOwnedNotification(id, userId);
        notification.setRead(true);
        changed(userId);
        return NotificationResponse.from(notification);
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        notificationRepository.markAllAsRead(userId);
        changed(userId);
    }

    // Hides the notification. The row is kept so redelivered events don't bring it back.
    @Transactional
    public void dismiss(Long id, Long userId) {
        getOwnedNotification(id, userId).setResolved(true);
        changed(userId);
    }

    // Lets the user's open streams (in every tab) know, once the change is committed.
    private void changed(Long userId) {
        eventPublisher.publishEvent(new NotificationsChanged(userId));
    }

    private Notification getOwnedNotification(Long id, Long userId) {
        return notificationRepository.findByIdAndUserIdAndResolvedFalse(id, userId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                NOT_FOUND,
                                "Notification not found"
                        )
                );
    }

    private static boolean isAlreadyApplied(Notification notification, ReceiptScanEvent event) {
        return notification.getLastEventAt() != null
                && event.getOccurredAt() != null
                && !eventTime(event).isAfter(notification.getLastEventAt());
    }

    /**
     * The event's time at the precision Postgres stores (microseconds). Without this, an event
     * stamped with nanoseconds always looks newer than its own stored copy, and a redelivered
     * duplicate would be applied again.
     */
    private static LocalDateTime eventTime(ReceiptScanEvent event) {
        return event.getOccurredAt() != null
                ? event.getOccurredAt().truncatedTo(ChronoUnit.MICROS)
                : null;
    }

    // Creates the scan's notification, or shows the existing one again as new and unread.
    private static Notification raise(Notification notification, ReceiptScanEvent event) {
        if (notification == null) {
            notification = new Notification();
            notification.setUserId(event.getUserId());
            notification.setScanId(event.getScanId());
        }

        notification.setRead(false);
        notification.setResolved(false);
        notification.setCreatedAt(LocalDateTime.now());

        return notification;
    }

    private static String readyMessage(ReceiptScanEvent event) {
        String store = event.getStoreName() != null
                ? event.getStoreName()
                : "your store";

        int itemCount = event.getItemCount() != null
                ? event.getItemCount()
                : 0;

        if (itemCount == 0) {
            return "We couldn't find any items on your receipt from "
                    + store
                    + ". Open it to fill them in.";
        }

        StringBuilder message = new StringBuilder("Your receipt from ")
                .append(store)
                .append(" has been scanned (")
                .append(itemCount)
                .append(itemCount == 1 ? " item" : " items");

        if (event.getTotalAmount() != null) {
            message.append(", ")
                    .append(event.getTotalAmount().setScale(2, RoundingMode.HALF_UP))
                    .append(" kr");
        }

        message.append(")");

        return message.append(". Check it before it's saved.").toString();
    }
}
