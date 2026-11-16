package com.backend.budgetservice.receipt;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(
        name = "merchant_budget_mappings",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_merchant_budget_user_store",
                        columnNames = {"user_id", "store_name"}
                )
        }
)
public class MerchantBudgetMapping {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "store_name", nullable = false, length = 255)
    private String storeName;

    @Column(name = "sub_budget_id", nullable = false)
    private Long subBudgetId;

    public MerchantBudgetMapping() {
    }

    public MerchantBudgetMapping(
            Long userId,
            String storeName,
            Long subBudgetId
    ) {
        this.userId = userId;
        this.storeName = storeName;
        this.subBudgetId = subBudgetId;
    }
}
