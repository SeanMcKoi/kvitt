package com.backend.receiptservice.scan;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

public record ScanResponse(
        String scanId,
        ScanStatus status,
        String fileName,
        String errorMessage,
        Long receiptId,
        Instant createdAt,
        Draft draft
) {

    /** The parsed receipt. Null until OCR has finished. */
    public record Draft(
            String storeName,
            String location,
            LocalDate receiptDate,
            BigDecimal totalAmount,
            List<Item> items
    ) {
    }

    public record Item(
            String name,
            BigDecimal quantity,
            BigDecimal price,
            String category
    ) {
    }

    public static ScanResponse from(ReceiptScan scan) {
        boolean hasDraft = scan.getStatus() == ScanStatus.READY_FOR_REVIEW
                || scan.getStatus() == ScanStatus.SUBMITTED;

        Draft draft = hasDraft
                ? new Draft(
                scan.getStoreName(),
                scan.getLocation(),
                scan.getReceiptDate(),
                scan.getTotalAmount(),
                scan.getDraftItems().stream()
                        .map(item -> new Item(
                                item.getName(),
                                item.getQuantity(),
                                item.getPrice(),
                                item.getCategory()
                        ))
                        .toList()
        )
                : null;

        return new ScanResponse(
                scan.getId(),
                scan.getStatus(),
                scan.getFileName(),
                scan.getErrorMessage(),
                scan.getReceiptId(),
                toInstant(scan.getCreatedAt()),
                draft
        );
    }

    // Timestamps are stored without a zone, in the JVM's zone
    private static Instant toInstant(LocalDateTime time) {
        return time != null
                ? time.atZone(ZoneId.systemDefault()).toInstant()
                : null;
    }
}
