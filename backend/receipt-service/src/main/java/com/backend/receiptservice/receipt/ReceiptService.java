package com.backend.receiptservice.receipt;

import com.backend.receiptservice.events.EventSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
    private final EventSender eventSender;

    @Transactional
    public Receipt createReceipt(Receipt receipt, Long userId) {

        receipt.setUserId(userId);

        attachItemsToReceipt(receipt);

        calculateAndVerifyTotal(receipt);

        Receipt savedReceipt =
                receiptRepository.save(receipt);

        eventSender.publishReceiptCreated(savedReceipt);

        return savedReceipt;
    }

    @Transactional
    public Receipt updateReceipt(
            Long receiptId,
            Receipt updatedReceipt,
            Long userId
    ) {

        Receipt existingReceipt =
                getReceiptById(receiptId);

        verifyOwnership(
                existingReceipt,
                userId
        );

        existingReceipt.setStoreName(
                updatedReceipt.getStoreName()
        );

        existingReceipt.setLocation(
                updatedReceipt.getLocation()
        );

        existingReceipt.setReceiptDate(
                updatedReceipt.getReceiptDate()
        );

        existingReceipt.getItems().clear();

        if (updatedReceipt.getItems() != null) {

            for (ReceiptItem item : updatedReceipt.getItems()) {

                item.setId(null);
                item.setReceipt(existingReceipt);

                existingReceipt.getItems().add(item);
            }
        }

        calculateAndVerifyTotal(existingReceipt);

        Receipt savedReceipt =
                receiptRepository.save(existingReceipt);

        eventSender.publishReceiptUpdated(savedReceipt);

        return savedReceipt;
    }

    @Transactional(readOnly = true)
    public Receipt getReceiptById(Long id) {

        return receiptRepository.findById(id)
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "Receipt not found with id: " + id
                        )
                );
    }

    @Transactional(readOnly = true)
    public List<Receipt> getReceiptsByUserId(Long userId) {

        return receiptRepository.findByUserId(userId);
    }

    @Transactional
    public void deleteReceipt(
            Long receiptId,
            Long userId
    ) {

        Receipt receipt =
                getReceiptById(receiptId);

        verifyOwnership(
                receipt,
                userId
        );

        receiptRepository.delete(receipt);

        log.info(
                "Deleted receipt #{} belonging to user #{}",
                receiptId,
                userId
        );

        eventSender.publishReceiptDeleted(
                receiptId,
                userId
        );
    }

    private void attachItemsToReceipt(Receipt receipt) {

        if (receipt.getItems() == null) {
            return;
        }

        for (ReceiptItem item : receipt.getItems()) {
            item.setReceipt(receipt);
        }
    }

    private void verifyOwnership(
            Receipt receipt,
            Long userId
    ) {

        if (!receipt.getUserId().equals(userId)) {

            throw new IllegalArgumentException(
                    "User does not own this receipt"
            );
        }
    }

    private void calculateAndVerifyTotal(
            Receipt receipt
    ) {

        BigDecimal receiptTotal =
                receipt.getTotalAmount() != null
                        ? receipt.getTotalAmount()
                        : BigDecimal.ZERO;

        BigDecimal calculatedTotal =
                BigDecimal.ZERO;

        if (receipt.getItems() != null) {

            for (ReceiptItem item : receipt.getItems()) {

                BigDecimal quantity =
                        item.getQuantity() != null
                                ? item.getQuantity()
                                : BigDecimal.ONE;

                BigDecimal price =
                        item.getPrice() != null
                                ? item.getPrice()
                                : BigDecimal.ZERO;

                calculatedTotal =
                        calculatedTotal.add(
                                price.multiply(quantity)
                        );
            }
        }

        if (
                calculatedTotal.compareTo(receiptTotal) == 0
                        && receiptTotal.compareTo(BigDecimal.ZERO) > 0
        ) {

            receipt.setIsVerified(true);
            receipt.setTotalAmount(
                    calculatedTotal
            );

            log.info(
                    "CHECKSUM MATCH: calculated={} receipt={}",
                    calculatedTotal,
                    receiptTotal
            );

        } else {

            receipt.setIsVerified(false);

            if (
                    receiptTotal.compareTo(
                            BigDecimal.ZERO
                    ) > 0
            ) {

                receipt.setTotalAmount(
                        receiptTotal
                );

            } else {

                receipt.setTotalAmount(
                        calculatedTotal
                );
            }

            log.warn(
                    "CHECKSUM MISMATCH: calculated={} receipt={}",
                    calculatedTotal,
                    receiptTotal
            );
        }
    }
}