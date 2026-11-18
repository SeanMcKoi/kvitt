package com.backend.budgetservice.budget;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SubBudgetServiceTest {

    private final SubBudgetRepository repository = mock(SubBudgetRepository.class);
    private final SubBudgetService service = new SubBudgetService(repository);

    @Test
    void createTrimsTheNameAndDefaultsTheColor() {
        when(repository.save(any(SubBudget.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SubBudget created = service.createSubBudget(1L, "  Dagligvarer ", new BigDecimal("4000"), " ");

        assertThat(created.getName()).isEqualTo("Dagligvarer");
        assertThat(created.getColor()).isEqualTo("#6366F1");
        assertThat(created.getUserId()).isEqualTo(1L);
    }

    @Test
    void blankNameOrNegativeAmountIsRejected() {
        assertThatThrownBy(() -> service.createSubBudget(1L, " ", BigDecimal.TEN))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.createSubBudget(1L, "Mat", new BigDecimal("-1")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.createSubBudget(1L, "Mat", null))
                .isInstanceOf(IllegalArgumentException.class);

        verify(repository, never()).save(any());
    }

    @Test
    void updateKeepsTheColorUnlessANewOneIsGiven() {
        SubBudget existing = new SubBudget(1L, "Mat", new BigDecimal("3000"), "#FF0000");
        when(repository.findByIdAndUserId(5L, 1L)).thenReturn(Optional.of(existing));
        when(repository.save(any(SubBudget.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.updateSubBudget(1L, 5L, "Dagligvarer", new BigDecimal("3500"));

        assertThat(existing.getName()).isEqualTo("Dagligvarer");
        assertThat(existing.getAmount()).isEqualByComparingTo("3500");
        assertThat(existing.getColor()).isEqualTo("#FF0000");

        service.updateSubBudget(1L, 5L, "Dagligvarer", new BigDecimal("3500"), "#00FF00");

        assertThat(existing.getColor()).isEqualTo("#00FF00");
    }

    @Test
    void anotherUsersSubBudgetCannotBeChangedOrDeleted() {
        when(repository.findByIdAndUserId(5L, 2L)).thenReturn(Optional.empty());

        assertThat(service.updateSubBudget(2L, 5L, "Mat", BigDecimal.TEN)).isEmpty();
        assertThat(service.deleteSubBudget(2L, 5L)).isFalse();
        verify(repository, never()).delete(any());
    }
}
