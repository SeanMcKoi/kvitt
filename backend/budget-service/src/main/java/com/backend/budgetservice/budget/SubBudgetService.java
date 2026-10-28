
package com.backend.budgetservice.budget;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class SubBudgetService {

    private final SubBudgetRepository subBudgetRepository;

    public SubBudgetService(SubBudgetRepository subBudgetRepository) {
        this.subBudgetRepository = subBudgetRepository;
    }

    public List<SubBudget> getSubBudgets(Long userId) {
        return subBudgetRepository.findAllByUserId(userId);
    }

    public SubBudget createSubBudget(
            Long userId,
            String name,
            BigDecimal amount
    ) {
        validateSubBudget(name, amount);

        SubBudget subBudget = new SubBudget(
                userId,
                name.trim(),
                amount
        );

        return subBudgetRepository.save(subBudget);
    }

    public Optional<SubBudget> updateSubBudget(
            Long userId,
            Long subBudgetId,
            String name,
            BigDecimal amount
    ) {
        validateSubBudget(name, amount);

        return subBudgetRepository
                .findByIdAndUserId(subBudgetId, userId)
                .map(subBudget -> {
                    subBudget.setName(name.trim());
                    subBudget.setAmount(amount);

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
}
