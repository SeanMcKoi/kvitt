package com.backend.receiptservice.receipt;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "receipt_items")
public class ReceiptItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "receipt_id",
            nullable = false
    )
    @JsonIgnore
    private Receipt receipt;

    @Column(nullable = false)
    private String name;

    @Column(
            nullable = false,
            precision = 10,
            scale = 2
    )
    private BigDecimal quantity;

    @Column(
            nullable = false,
            precision = 10,
            scale = 2
    )
    private BigDecimal price;

    private String category;
}