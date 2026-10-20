package com.backend.receiptservice.scan;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "receipt_scan_images")
public class ReceiptScanImage {

    @Id
    @Column(name = "scan_id")
    private String scanId;

    @Column(nullable = false)
    private byte[] data;
}
