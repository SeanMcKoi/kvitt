package com.backend.kvitt.events;

/**
 * The event types carried in {@link ReceiptScanEvent#getEventType()} on the receipt-scan-events topic.
 */
public final class ReceiptScanEventTypes {

    /** OCR finished; the draft is waiting for the user to verify it. */
    public static final String COMPLETED = "ReceiptScanCompleted";

    /** OCR failed; the user can retry or discard the scan. */
    public static final String FAILED = "ReceiptScanFailed";

    /** A failed scan was queued again. */
    public static final String RETRIED = "ReceiptScanRetried";

    /** The user verified the draft and it was saved as a receipt. */
    public static final String SUBMITTED = "ReceiptScanSubmitted";

    /** The user threw the scan away. */
    public static final String DISCARDED = "ReceiptScanDiscarded";

    private ReceiptScanEventTypes() {
    }
}
