package com.backend.notificationservice.notification;

public enum NotificationType {

    // A receipt scan finished and the parsed receipt is waiting for the user to verify it.
    RECEIPT_READY,

    // A receipt scan failed. The user can retry it (the image is kept) or discard it.
    RECEIPT_SCAN_FAILED
}
