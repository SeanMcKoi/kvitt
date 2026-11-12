
package com.backend.budgetservice.budget;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SubBudgetService {

    private static final String DEFAULT_COLOR = "#6366F1";

    private final SubBudgetRepository subBudgetRepository;

    public List<SubBudget> getSubBudgets(Long userId) {
        return subBudgetRepository.findAllByUserId(userId);
    }

    public SubBudget createSubBudget(
            Long userId,
            String name,
            BigDecimal amount
    ) {
        return createSubBudget(userId, name, amount, DEFAULT_COLOR);
    }

    public SubBudget createSubBudget(
            Long userId,
            String name,
            BigDecimal amount,
            String color
    ) {
        validateSubBudget(name, amount);

        SubBudget subBudget = new SubBudget(
                userId,
                name.trim(),
                amount,
                normalizeColor(color)
        );

        return subBudgetRepository.save(subBudget);
    }

    public Optional<SubBudget> updateSubBudget(
            Long userId,
            Long subBudgetId,
            String name,
            BigDecimal amount
    ) {
        return updateSubBudget(
                userId,
                subBudgetId,
                name,
                amount,
                null
        );
    }

    public Optional<SubBudget> updateSubBudget(
            Long userId,
            Long subBudgetId,
            String name,
            BigDecimal amount,
            String color
    ) {
        validateSubBudget(name, amount);

        return subBudgetRepository
                .findByIdAndUserId(subBudgetId, userId)
                .map(subBudget -> {
                    subBudget.setName(name.trim());
                    subBudget.setAmount(amount);

                    if (color != null && !color.isBlank()) {
                        subBudget.setColor(normalizeColor(color));
                    }

                    return subBudgetRepository.save(subBudget);
                });
    }

    public boolean deleteSubBudget(
            Long userId,
            Long subBudgetId
    ) {
        Optional<SubBudget> subBudget =
                subBudgetRepository.findByIdAndUserId(
                        subBudgetId,
                        userId
                );

        if (subBudget.isEmpty()) {
            return false;
        }

        subBudgetRepository.delete(subBudget.get());
        return true;
    }

    private void validateSubBudget(
            String name,
            BigDecimal amount
    ) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Sub-budget name cannot be empty"
            );
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Sub-budget amount cannot be negative"
            );
        }
    }

    private String normalizeColor(String color) {
        if (color == null || color.isBlank()) {
            return DEFAULT_COLOR;
        }

        return color.trim();
    }
}
