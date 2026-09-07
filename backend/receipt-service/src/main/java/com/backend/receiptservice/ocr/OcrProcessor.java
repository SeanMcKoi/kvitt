package com.backend.receiptservice.ocr;

import com.backend.receiptservice.receipt.Receipt;
import com.backend.receiptservice.receipt.ReceiptItem;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// TODO: Implement actual OCR processing

@Slf4j
@Component
public class OcrProcessor {

    public Receipt extractReceiptData(MultipartFile file) {
        log.info("Processing OCR tracking details for image file: {}", file.getOriginalFilename());

        // Simulating the extraction delay and parsing logic
        try { Thread.sleep(300); } catch (InterruptedException ignored) {}

        Receipt simulatedReceipt = new Receipt();
        simulatedReceipt.setStoreName("REMA 1000");
        simulatedReceipt.setReceiptDate(LocalDate.now());

        List<ReceiptItem> extractedItems = new ArrayList<>();

        ReceiptItem milk = new ReceiptItem();
        milk.setName("Milk");
        milk.setQuantity(BigDecimal.valueOf(1));
        milk.setPrice(BigDecimal.valueOf(25.00));
        milk.setCategory("GROCERIES"); // Hardcoded categorizer logic mapping rule
        extractedItems.add(milk);

        ReceiptItem bread = new ReceiptItem();
        bread.setName("Bread");
        bread.setQuantity(BigDecimal.valueOf(1));
        bread.setPrice(BigDecimal.valueOf(35.00));
        bread.setCategory("GROCERIES");
        extractedItems.add(bread);

        simulatedReceipt.setItems(extractedItems);
        return simulatedReceipt;
    }
}
