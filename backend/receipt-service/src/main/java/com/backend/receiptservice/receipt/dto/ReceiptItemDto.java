package com.backend.receiptservice.receipt.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class ReceiptItemDto {
    private String name;
    private BigDecimal quantity;
    private BigDecimal price;
    private String category;
}
