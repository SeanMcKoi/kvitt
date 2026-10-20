package com.backend.kvitt.events;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Asks a scan worker to run OCR on a stored receipt scan. Carries only the scan id; the image
 * stays in receipt-service's database. Delivered at least once: the worker claims the scan
 * atomically, so a duplicate request is a no-op.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReceiptScanRequest {

    private String scanId;
    private Long userId;
    private LocalDateTime requestedAt;
}
