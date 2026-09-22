package com.backend.budgetservice.budget;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BudgetHistoryRepository extends JpaRepository<BudgetHistory, Long> {

    List<BudgetHistory> findByUserIdOrderByYearDescMonthDesc(Long userId);

    Optional<BudgetHistory> findByUserIdAndYearAndMonth(
            Long userId,
            int year,
            int month
    );
}