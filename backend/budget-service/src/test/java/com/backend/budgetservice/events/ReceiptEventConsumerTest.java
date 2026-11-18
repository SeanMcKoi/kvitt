package com.backend.budgetservice.events;

import com.backend.budgetservice.budget.MerchantCategoryService;
import com.backend.budgetservice.budget.SubBudget;
import com.backend.budgetservice.budget.SubBudgetRepository;
import com.backend.budgetservice.receipt.MerchantBudgetMapping;
import com.backend.budgetservice.receipt.MerchantBudgetMappingRepository;
import com.backend.budgetservice.receipt.MerchantBudgetMappingService;
import com.backend.budgetservice.receipt.Receipt;
import com.backend.budgetservice.receipt.ReceiptRepository;
import com.backend.kvitt.events.ReceiptEvent;
import com.backend.kvitt.events.ReceiptEventTypes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ReceiptEventConsumerTest {

    private static final long USER = 1L;

    private final ReceiptRepository receipts = mock(ReceiptRepository.class);
    private final SubBudgetRepository subBudgets = mock(SubBudgetRepository.class);
    private final MerchantBudgetMappingRepository mappings = mock(MerchantBudgetMappingRepository.class);

    private final ReceiptEventConsumer consumer = new ReceiptEventConsumer(
            receipts,
            new MerchantCategoryService(),
            new MerchantBudgetMappingService(mappings, subBudgets),
            subBudgets
    );

    @BeforeEach
    void defaults() {
        when(receipts.findById(any())).thenReturn(Optional.empty());
        when(mappings.findByUserIdAndStoreName(any(), any())).thenReturn(Optional.empty());
        when(mappings.findAll()).thenReturn(List.of());
        when(subBudgets.findAllByUserId(USER)).thenReturn(List.of(
                subBudget(10L, "Dagligvarer"),
                subBudget(20L, "Alcohol")
        ));
    }

    @Test
    void groceryStoreLandsInTheDagligvarerSubBudget() {
        consumer.consume(event(ReceiptEventTypes.CREATED, "REMA 1000"));

        Receipt saved = saved();
        assertThat(saved.getReceiptId()).isEqualTo(42L);
        assertThat(saved.getCategory()).isEqualTo("GROCERIES");
        assertThat(saved.getSubBudgetId()).isEqualTo(10L);
        assertThat(saved.getTotalAmount()).isEqualByComparingTo("199.90");
    }

    @Test
    void categoryMatchingASubBudgetNameIsUsed() {
        consumer.consume(event(ReceiptEventTypes.CREATED, "Vinmonopolet"));

        assertThat(saved().getSubBudgetId()).isEqualTo(20L);
    }

    @Test
    void usersOwnStoreMappingWinsOverTheCategory() {
        MerchantBudgetMapping mapping = new MerchantBudgetMapping(USER, "KIWI", 30L);
        when(mappings.findAll()).thenReturn(List.of(mapping));

        consumer.consume(event(ReceiptEventTypes.UPDATED, "KIWI 512 SOLLI"));

        assertThat(saved().getSubBudgetId()).isEqualTo(30L);
    }

    @Test
    void unknownStoreHasNoCategoryOrSubBudget() {
        consumer.consume(event(ReceiptEventTypes.CREATED, "Ukjent Butikk"));

        Receipt saved = saved();
        assertThat(saved.getCategory()).isNull();
        assertThat(saved.getSubBudgetId()).isNull();
    }

    @Test
    void deleteRemovesTheReceipt() {
        Receipt existing = new Receipt(42L, USER, LocalDate.of(2026, 11, 1), BigDecimal.TEN);
        when(receipts.findById(42L)).thenReturn(Optional.of(existing));

        consumer.consume(event(ReceiptEventTypes.DELETED, "KIWI"));

        verify(receipts).delete(existing);
    }

    @Test
    void eventsWithoutTypeOrUserAreIgnored() {
        ReceiptEvent noType = event(null, "KIWI");
        ReceiptEvent noUser = event(ReceiptEventTypes.CREATED, "KIWI");
        noUser.setUserId(null);

        consumer.consume(noType);
        consumer.consume(noUser);

        verifyNoInteractions(receipts);
    }

    private Receipt saved() {
        ArgumentCaptor<Receipt> captor = ArgumentCaptor.forClass(Receipt.class);
        verify(receipts).save(captor.capture());
        return captor.getValue();
    }

    private static ReceiptEvent event(String type, String store) {
        return ReceiptEvent.builder()
                .eventId("event-1")
                .eventType(type)
                .receiptId(42L)
                .userId(USER)
                .storeName(store)
                .receiptDate(LocalDate.of(2026, 11, 1))
                .totalAmount(new BigDecimal("199.90"))
                .build();
    }

    private static SubBudget subBudget(long id, String name) {
        SubBudget subBudget = new SubBudget(USER, name, new BigDecimal("1000"));
        ReflectionTestUtils.setField(subBudget, "id", id);
        return subBudget;
    }
}
