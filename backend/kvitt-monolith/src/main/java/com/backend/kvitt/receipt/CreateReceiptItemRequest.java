package com.backend.kvitt.receipt;

import java.math.BigDecimal;

public record CreateReceiptItemRequest(
        String name,
        BigDecimal quantity,
        BigDecimal price
) {
}
