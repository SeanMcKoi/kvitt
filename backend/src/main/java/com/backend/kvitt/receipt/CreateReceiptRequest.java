package com.backend.kvitt.receipt;

import java.math.BigDecimal;

public record CreateReceiptRequest(
        String storeName,
        String receiptDate,
        BigDecimal totalAmount
) {
}