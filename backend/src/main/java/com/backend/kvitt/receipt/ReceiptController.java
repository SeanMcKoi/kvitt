package com.backend.kvitt.receipt;

import com.backend.kvitt.ocr.OcrResponse;
import com.backend.kvitt.ocr.OcrService;
import com.backend.kvitt.user.User;
import com.backend.kvitt.user.UserRepository;
import net.sourceforge.tess4j.TesseractException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

@CrossOrigin(origins = "http://localhost:5173")
@RestController
@RequestMapping("/api/receipts")
public class ReceiptController {

    private final ReceiptService receiptService;
    private final OcrService ocrService;
    private final UserRepository userRepository;

    public ReceiptController(
            ReceiptService receiptService,
            OcrService ocrService,
            UserRepository userRepository
    ) {
        this.receiptService = receiptService;
        this.ocrService = ocrService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public List<Receipt> getAllReceipts() {
        return receiptService.getAllReceipts();
    }

    @GetMapping("/{id}")
    public Receipt getReceipt(
            @PathVariable Long id
    ) {
        return receiptService.getReceipt(id);
    }

    @PostMapping
    public Receipt createReceipt(
            @RequestBody CreateReceiptRequest request,
            @AuthenticationPrincipal UserDetails userDetails  // Get logged-in user
    ) {
        // Get the authenticated user
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Create receipt
        Receipt receipt = new Receipt();
        receipt.setStoreName(request.storeName());
        receipt.setReceiptDate(request.receiptDate() != null ?
                LocalDate.parse(request.receiptDate()) : LocalDate.now());
        receipt.setTotalAmount(request.totalAmount());
        receipt.setUser(user);

        return receiptService.saveReceipt(receipt);
    }

    @PostMapping(
            value = "/ocr",
            consumes = "multipart/form-data",
            produces = "application/json"
    )
    public Receipt processReceipt(
            @RequestParam("image")
            MultipartFile image,

            @RequestParam("userId")
            Long userId
    ) throws IOException, TesseractException {

        /*
         * 1. Run OCR.
         */
        OcrResponse ocrResponse =
                ocrService.extractText(image);

        /*
         * 2. Find the user.
         */
        User user =
                userRepository.findById(userId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "User not found: "
                                                + userId
                                )
                        );

        /*
         * 3. Save OCR result to:
         *
         * receipts
         * receipt_items
         */
        return receiptService.saveFromOcr(
                ocrResponse,
                user
        );
    }
}