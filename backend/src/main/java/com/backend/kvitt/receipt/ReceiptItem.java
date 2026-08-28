package com.backend.kvitt.receipt;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
@Getter
@Entity
@Table(name = "receipt_items")
public class ReceiptItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Setter
    @Column(nullable = false)
    private String name;
    @Setter
    @Column(nullable = false)
    private BigDecimal quantity;
    @Setter
    @Column(nullable = false)
    private BigDecimal price;
    @Setter
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "receipt_id",
            nullable = false
    )
    @JsonIgnore
    private Receipt receipt;
}