package com.backend.notificationservice.notification;

import com.backend.notificationservice.security.CurrentUserId;
import com.backend.notificationservice.stream.NotificationStreams;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final NotificationStreams notificationStreams;

    public NotificationController(
            NotificationService notificationService,
            NotificationStreams notificationStreams
    ) {
        this.notificationService = notificationService;
        this.notificationStreams = notificationStreams;
    }

    /**
     * Server-Sent Events: sends "changed" whenever the user's notifications change, so the
     * browser can reload them at once instead of waiting for its next poll.
     */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(
            @CurrentUserId Long userId
    ) {
        return notificationStreams.open(userId);
    }

    @GetMapping
    public ResponseEntity<List<NotificationResponse>> getNotifications(
            @CurrentUserId Long userId
    ) {
        return ResponseEntity.ok(
                notificationService.getNotifications(userId)
        );
    }

    @PutMapping("/{id}/read")
    public ResponseEntity<NotificationResponse> markAsRead(
            @PathVariable Long id,
            @CurrentUserId Long userId
    ) {
        return ResponseEntity.ok(
                notificationService.markAsRead(id, userId)
        );
    }

    @PutMapping("/read-all")
    public ResponseEntity<Void> markAllAsRead(
            @CurrentUserId Long userId
    ) {
        notificationService.markAllAsRead(userId);

        return ResponseEntity.noContent().build();
    }

    // Dismisses (hides) a notification. Discarding a scan resolves its notification automatically.
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> dismissNotification(
            @PathVariable Long id,
            @CurrentUserId Long userId
    ) {
        notificationService.dismiss(id, userId);

        return ResponseEntity.noContent().build();
    }
}
