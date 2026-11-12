
package com.backend.budgetservice.budget;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SubBudgetRepository extends JpaRepository<SubBudget, Long> {

    List<SubBudget> findAllByUserId(Long userId);

    Optional<SubBudget> findByIdAndUserId(Long id, Long userId);

    void deleteByIdAndUserId(Long id, Long userId);
}
