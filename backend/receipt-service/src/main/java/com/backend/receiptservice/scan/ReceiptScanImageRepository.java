package com.backend.receiptservice.scan;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ReceiptScanImageRepository extends JpaRepository<ReceiptScanImage, String> {
}
