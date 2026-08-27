package com.backend.kvitt.receipt;

import com.backend.kvitt.user.User;
import jakarta.persistence.*;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "receipts")
public class Receipt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Setter
    private String storeName;

    @Setter
    private LocalDate receiptDate;

    @Setter
    private BigDecimal totalAmount;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    public Receipt() {
    }

    public Long getId() {
        return id;
    }

    public String getStoreName() {
        return storeName;
    }

    public LocalDate getReceiptDate() {
        return receiptDate;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }
}