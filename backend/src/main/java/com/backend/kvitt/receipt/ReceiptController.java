package com.backend.kvitt.receipt;

import com.backend.kvitt.ocr.OcrService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@CrossOrigin(origins = "http://localhost:5173")
@RestController
@RequestMapping("/api/receipts")
public class ReceiptController {

    private final ReceiptService receiptService;
    private final OcrService ocrService;

    public ReceiptController(ReceiptService receiptService, OcrService ocrService) {
        this.receiptService = receiptService;
        this.ocrService = ocrService;
    }

    @GetMapping
    public List<Receipt> getAllReceipts() {
        return receiptService.getAllReceipts();
    }

    @GetMapping("/{id}")
    public Receipt getReceipt(@PathVariable Long id) {
        return receiptService.getReceipt(id);
    }

    @PostMapping
    public Receipt createReceipt(@RequestBody Receipt receipt) {
        return receiptService.saveReceipt(receipt);
    }

    @PostMapping("/ocr")
    public String processReceipt(@RequestParam("image") MultipartFile image) {
        return ocrService.processImage(image);
    }
}
