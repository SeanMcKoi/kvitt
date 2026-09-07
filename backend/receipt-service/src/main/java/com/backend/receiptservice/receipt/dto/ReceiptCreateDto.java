package com.backend.receiptservice.receipt.dto;

import lombok.Data;
import java.time.LocalDate;
import java.util.List;

@Data
public class ReceiptCreateDto {
    private String storeName;
    private String location;
    private LocalDate receiptDate;
    private List<ReceiptItemDto> items;
}
