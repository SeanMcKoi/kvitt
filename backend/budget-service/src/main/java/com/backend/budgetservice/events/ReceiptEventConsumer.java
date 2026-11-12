package com.backend.budgetservice.events;

import com.backend.budgetservice.budget.MerchantCategoryService;
import com.backend.budgetservice.budget.SubBudget;
import com.backend.budgetservice.budget.SubBudgetRepository;
import com.backend.budgetservice.receipt.MerchantBudgetMapping;
import com.backend.budgetservice.receipt.MerchantBudgetMappingService;
import com.backend.budgetservice.receipt.Receipt;
import com.backend.budgetservice.receipt.ReceiptRepository;
import com.backend.kvitt.events.KvittTopics;
import com.backend.kvitt.events.ReceiptEvent;
import com.backend.kvitt.events.ReceiptEventTypes;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

@Component
@Profile("kafka")
@RequiredArgsConstructor
public class ReceiptEventConsumer {

    private final ReceiptRepository receiptRepository;
    private final MerchantCategoryService merchantCategoryService;
    private final MerchantBudgetMappingService merchantBudgetMappingService;
    private final SubBudgetRepository subBudgetRepository;

    @KafkaListener(
            topics = KvittTopics.RECEIPT_EVENTS,
            groupId = "budget-service"
    )
    @Transactional
    public void consume(ReceiptEvent event) {
        if (event.getEventType() == null) {
            return;
        }

        switch (event.getEventType()) {
            case ReceiptEventTypes.CREATED:
            case ReceiptEventTypes.UPDATED:
                saveReceipt(event);
                break;

            case ReceiptEventTypes.DELETED:
                if (event.getReceiptId() != null) {
                    receiptRepository.findById(event.getReceiptId())
                            .ifPresent(receiptRepository::delete);
                }
                break;

            default:
                break;
        }
    }

    private void saveReceipt(ReceiptEvent event) {
        if (event.getReceiptId() == null || event.getUserId() == null) {
            return;
        }

        Receipt receipt = receiptRepository.findById(event.getReceiptId())
                .orElseGet(Receipt::new);

        receipt.setReceiptId(event.getReceiptId());
        receipt.setUserId(event.getUserId());
        receipt.setReceiptDate(event.getReceiptDate());
        receipt.setTotalAmount(event.getTotalAmount());
        receipt.setStoreName(event.getStoreName());

        var category = merchantCategoryService
                .findCategory(event.getStoreName());

        receipt.setCategory(
                category.map(MerchantCategoryService.MerchantCategory::category)
                        .orElse(null)
        );

        MerchantBudgetMapping mapping = merchantBudgetMappingService
                .findMapping(event.getUserId(), event.getStoreName())
                .orElse(null);

        if (mapping != null) {
            receipt.setSubBudgetId(mapping.getSubBudgetId());
        } else {

            Long subBudgetId = category
                    .map(foundCategory -> findSubBudget(
                            event.getUserId(),
                            foundCategory.category()
                    ))
                    .orElse(null);

            receipt.setSubBudgetId(subBudgetId);
        }

        receiptRepository.save(receipt);
    }

    private Long findSubBudget(Long userId, String category) {
        List<SubBudget> subBudgets =
                subBudgetRepository.findAllByUserId(userId);

        return subBudgets.stream()
                .filter(subBudget ->
                        categoryMatches(category, subBudget.getName()))
                .map(SubBudget::getId)
                .findFirst()
                .orElse(null);
    }


    private boolean categoryMatches(String category, String subBudgetName) {
        String normalizedCategory = normalize(category);
        String normalizedName = normalize(subBudgetName);

        if (normalizedCategory.equals(normalizedName)) {
            return true;
        }

        return normalizedCategory.equals("GROCERIES")
                && normalizedName.equals("DAGLIGVARER");
    }


    private String normalize(String value) {
        if (value == null) {
            return "";
        }

        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9]", "");
    }
}
