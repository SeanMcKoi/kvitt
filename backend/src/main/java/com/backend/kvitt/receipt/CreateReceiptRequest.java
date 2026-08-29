package com.backend.kvitt.receipt;

import java.math.BigDecimal;
import java.util.List;

public record CreateReceiptRequest(
        String storeName,
        String receiptDate,
        BigDecimal totalAmount,
        List<CreateReceiptItemRequest> items
) {
}