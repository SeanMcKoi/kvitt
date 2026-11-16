
package com.backend.budgetservice.receipt;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MerchantBudgetMappingRepository
        extends JpaRepository<MerchantBudgetMapping, Long> {

    Optional<MerchantBudgetMapping> findByUserIdAndStoreName(
            Long userId,
            String storeName
    );
}
