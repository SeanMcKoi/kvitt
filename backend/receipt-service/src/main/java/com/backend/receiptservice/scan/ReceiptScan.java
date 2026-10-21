package com.backend.receiptservice.scan;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "receipt_scans")
public class ReceiptScan {

    @Id
    private String id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ScanStatus status;

    @Column(name = "file_name")
    private String fileName;

    @Column(name = "content_type")
    private String contentType;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "error_message")
    private String errorMessage;

    // Parsed draft

    @Column(name = "store_name")
    private String storeName;

    private String location;

    @Column(name = "receipt_date")
    private LocalDate receiptDate;

    @Column(name = "total_amount", precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "receipt_scan_items",
            joinColumns = @JoinColumn(name = "scan_id")
    )
    @OrderColumn(name = "position")
    @BatchSize(size = 50)
    private List<ScanDraftItem> draftItems = new ArrayList<>();

    @Column(name = "receipt_id")
    private Long receiptId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "processing_started_at")
    private LocalDateTime processingStartedAt;

    @Column(nullable = false)
    private Long version;

    public ReceiptScan(
            String id,
            Long userId,
            String fileName,
            String contentType
    ) {
        this.id = id;
        this.userId = userId;
        this.fileName = fileName;
        this.contentType = contentType;
        this.status = ScanStatus.QUEUED;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
        this.version = 0L;
    }

    public void changeStatus(ScanStatus status) {
        this.status = status;
        this.updatedAt = LocalDateTime.now();
        this.version++;
    }
}
