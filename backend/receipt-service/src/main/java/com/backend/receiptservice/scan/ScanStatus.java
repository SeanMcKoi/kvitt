package com.backend.receiptservice.scan;

import java.util.EnumSet;
import java.util.Set;

public enum ScanStatus {

    /** Uploaded and waiting for a worker. */
    QUEUED,

    /** A worker is running OCR on it. */
    PROCESSING,

    /** OCR finished; the draft is waiting for the user to verify it. */
    READY_FOR_REVIEW,

    /** OCR failed. The image is kept so the user can retry. */
    FAILED,

    /** The user verified the draft and it was saved as a receipt. */
    SUBMITTED,

    /** The user threw the scan away. */
    DISCARDED;

    /** Scans the user still has to act on or wait for. */
    public static final Set<ScanStatus> OPEN =
            EnumSet.of(QUEUED, PROCESSING, READY_FOR_REVIEW, FAILED);
}
