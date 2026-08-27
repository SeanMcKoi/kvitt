package com.backend.kvitt.receipt;

import com.backend.kvitt.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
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

    @Setter
    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    public Receipt() {
    }

}