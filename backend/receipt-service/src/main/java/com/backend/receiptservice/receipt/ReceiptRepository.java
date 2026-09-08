package com.backend.receiptservice.receipt;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReceiptRepository extends JpaRepository<Receipt, Long> {
    // Required endpoint: GET /api/receipts/user/{userId}
    List<Receipt> findByUserId(Long userId);
}
