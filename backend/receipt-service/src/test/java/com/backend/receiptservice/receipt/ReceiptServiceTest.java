package com.backend.receiptservice.receipt;

import com.backend.receiptservice.events.EventSender;
import com.backend.receiptservice.ocr.ItemCategorizer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ReceiptServiceTest {

    private final ReceiptRepository repository = mock(ReceiptRepository.class);
    private final EventSender eventSender = mock(EventSender.class);
    private final ReceiptService service = new ReceiptService(repository, eventSender, new ItemCategorizer());

    @BeforeEach
    void saveReturnsTheReceipt() {
        when(repository.save(any(Receipt.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void receiptIsVerifiedWhenItemsAddUpToThePrintedTotal() {
        Receipt receipt = receipt("62.80", item("TINE LETTMELK 1L", "1", "22.90"), item("GROVBRØD 750G", "1", "39.90"));

        Receipt saved = service.createReceipt(receipt, 1L);

        assertThat(saved.getUserId()).isEqualTo(1L);
        assertThat(saved.getIsVerified()).isTrue();
        assertThat(saved.getTotalAmount()).isEqualByComparingTo("62.80");
        assertThat(saved.getItems()).allSatisfy(item -> assertThat(item.getReceipt()).isSameAs(saved));
        verify(eventSender).publishReceiptCreated(saved);
    }

    @Test
    void mismatchKeepsThePrintedTotalButIsNotVerified() {
        Receipt saved = service.createReceipt(receipt("100.00", item("TINE LETTMELK 1L", "1", "22.90")), 1L);

        assertThat(saved.getIsVerified()).isFalse();
        assertThat(saved.getTotalAmount()).isEqualByComparingTo("100.00");
    }

    @Test
    void missingTotalIsCalculatedFromQuantityTimesPrice() {
        Receipt saved = service.createReceipt(receipt(null, item("TINE LETTMELK 1L", "2", "22.90"), item("BANANER", null, "10.00")), 1L);

        assertThat(saved.getIsVerified()).isFalse();
        assertThat(saved.getTotalAmount()).isEqualByComparingTo("55.80");
    }

    @Test
    void missingCategoriesAreFilledInButChosenOnesAreKept() {
        ReceiptItem milk = item("TINE LETTMELK 1L", "1", "22.90");
        ReceiptItem bananas = item("BANANER", "1", "20.00");
        bananas.setCategory("SNACKS_AND_SWEETS");
        ReceiptItem blank = item("PANT", "1", "3.00");
        blank.setCategory(" ");

        service.createReceipt(receipt("45.90", milk, bananas, blank), 1L);

        assertThat(milk.getCategory()).isEqualTo("DAIRY_AND_EGGS");
        assertThat(bananas.getCategory()).isEqualTo("SNACKS_AND_SWEETS");
        assertThat(blank.getCategory()).isEqualTo("DEPOSIT");
    }

    @Test
    void updateReplacesTheItemsAndPublishesAnUpdate() {
        Receipt existing = receipt("22.90", item("TINE LETTMELK 1L", "1", "22.90"));
        existing.setId(7L);
        existing.setUserId(1L);
        when(repository.findById(7L)).thenReturn(Optional.of(existing));

        ReceiptItem replacement = item("NORVEGIA 1KG", "1", "129.90");
        replacement.setId(99L);
        Receipt update = receipt(null, replacement);
        update.setStoreName("KIWI");

        Receipt saved = service.updateReceipt(7L, update, 1L);

        assertThat(saved.getStoreName()).isEqualTo("KIWI");
        assertThat(saved.getItems()).singleElement().satisfies(item -> {
            assertThat(item.getName()).isEqualTo("NORVEGIA 1KG");
            assertThat(item.getId()).isNull();
            assertThat(item.getReceipt()).isSameAs(existing);
            assertThat(item.getCategory()).isEqualTo("DAIRY_AND_EGGS");
        });
        assertThat(saved.getTotalAmount()).isEqualByComparingTo("22.90");
        assertThat(saved.getIsVerified()).isFalse();
        verify(eventSender).publishReceiptUpdated(saved);
    }

    @Test
    void anotherUsersReceiptLooksLikeItDoesNotExist() {
        Receipt receipt = receipt("10.00");
        receipt.setUserId(1L);
        when(repository.findById(7L)).thenReturn(Optional.of(receipt));

        assertThatThrownBy(() -> service.getReceiptById(7L, 2L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        assertThatThrownBy(() -> service.deleteReceipt(7L, 2L))
                .isInstanceOf(ResponseStatusException.class);

        verify(repository, never()).delete(any());
        verifyNoInteractions(eventSender);
    }

    @Test
    void deletePublishesADeleteForTheOwner() {
        Receipt receipt = receipt("10.00");
        receipt.setUserId(1L);
        when(repository.findById(7L)).thenReturn(Optional.of(receipt));

        service.deleteReceipt(7L, 1L);

        verify(repository).delete(receipt);
        verify(eventSender).publishReceiptDeleted(7L, 1L);
    }

    private static Receipt receipt(String total, ReceiptItem... items) {
        Receipt receipt = new Receipt();
        receipt.setStoreName("REMA 1000");
        receipt.setTotalAmount(total == null ? null : new BigDecimal(total));
        receipt.setItems(new ArrayList<>(List.of(items)));
        return receipt;
    }

    private static ReceiptItem item(String name, String quantity, String price) {
        ReceiptItem item = new ReceiptItem();
        item.setName(name);
        item.setQuantity(quantity == null ? null : new BigDecimal(quantity));
        item.setPrice(new BigDecimal(price));
        return item;
    }
}
