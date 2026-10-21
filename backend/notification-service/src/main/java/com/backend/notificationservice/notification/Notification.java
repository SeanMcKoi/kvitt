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

    @Column(name = "scan_id", unique = true)
    private String scanId;

    @Column(name = "is_read", nullable = false)
    private boolean read = false;

    // Hidden: the scan was submitted, discarded or retried, or the user dismissed it
    @Column(nullable = false)
    private boolean resolved = false;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "last_scan_version")
    private Long lastScanVersion;
}
