package com.backend.notificationservice.notification;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "notifications")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationType type;

    @Column(nullable = false)
    private String title;

    private String message;

    // The receipt scan this notification is about; the draft itself lives in receipt-service.
    @Column(name = "scan_id", unique = true)
    private String scanId;

    @Column(name = "is_read", nullable = false)
    private boolean read = false;

    // Hidden from the user: the scan was submitted, discarded or retried, or the user dismissed it.
    @Column(nullable = false)
    private boolean resolved = false;

    // When the notification was last (re)raised.
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    // occurredAt of the last scan event applied, used to ignore duplicate and stale events.
    @Column(name = "last_event_at")
    private LocalDateTime lastEventAt;
}
