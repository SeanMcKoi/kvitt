package com.backend.receiptservice.receipt;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReceiptService {

    private final ReceiptRepository receiptRepository;
    private final com.backend.receiptservice.events.EventSender eventProducer;

    @Transactional
    public Receipt createReceipt(Receipt receipt, Long userId) {
        receipt.setUserId(userId);

        if (receipt.getItems() != null && !receipt.getItems().isEmpty()) {
            BigDecimal total = BigDecimal.ZERO;
            for (ReceiptItem item : receipt.getItems()) {
                item.setReceipt(receipt);
                BigDecimal itemQuantity = item.getQuantity() != null ? item.getQuantity() : BigDecimal.ONE;
                total = total.add(item.getPrice().multiply(itemQuantity));
            }
            receipt.setTotalAmount(total);
        } else {
            receipt.setTotalAmount(BigDecimal.ZERO);
        }

        Receipt savedReceipt = receiptRepository.save(receipt);

        eventProducer.publishReceiptCreated(savedReceipt);

        return savedReceipt;
    }


    @Transactional(readOnly = true)
    public Receipt getReceiptById(Long id) {
        return receiptRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Receipt not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public List<Receipt> getReceiptsByUserId(Long userId) {
        return receiptRepository.findByUserId(userId);
    }

    @Transactional
    public void deleteReceipt(Long id) {
        Receipt receipt = getReceiptById(id);
        receiptRepository.delete(receipt);
        log.info("Deleted Receipt #{} from database", id);

        eventProducer.publishReceiptDeleted(id, receipt.getUserId());
    }

    @Transactional(readOnly = true)
    public List<Receipt> getAllReceipts() {
        List<Receipt> receipts = receiptRepository.findAll();
        log.info("Spring Boot fant totalt {} kvitteringer i DB.", receipts.size());
        return receipts;
    }

}
