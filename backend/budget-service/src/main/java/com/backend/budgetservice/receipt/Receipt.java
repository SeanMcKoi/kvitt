package com.backend.budgetservice.receipt;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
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

    public Long getReceiptId() {
        return receiptId;
    }

    public void setReceiptId(Long receiptId) {
        this.receiptId = receiptId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public LocalDate getReceiptDate() {
        return receiptDate;
    }

    public void setReceiptDate(LocalDate receiptDate) {
        this.receiptDate = receiptDate;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }
}