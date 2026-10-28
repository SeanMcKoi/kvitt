package com.backend.budgetservice.receipt;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Getter
@Setter
@Table(name = "receipt_spending")
public class Receipt {

    @Id
    @Column(name = "receipt_id")
    private Long receiptId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "receipt_date")
    private LocalDate receiptDate;

    @Column(name = "total_amount")
    private BigDecimal totalAmount;

    @Column(name = "store_name")
    private String storeName;

    @Column(name = "category")
    private String category;

    @Column(name = "sub_budget_id")
    private Long subBudgetId;

    public Receipt() {
    }

    public Receipt(
            Long receiptId,
            Long userId,
            LocalDate receiptDate,
            BigDecimal totalAmount
    ) {
        this.receiptId = receiptId;
        this.userId = userId;
        this.receiptDate = receiptDate;
        this.totalAmount = totalAmount;
    }
}
