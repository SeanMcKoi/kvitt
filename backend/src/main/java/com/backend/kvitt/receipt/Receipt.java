package com.backend.kvitt.receipt;
import com.backend.kvitt.user.User;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
@Getter
@Entity
@Table(name = "receipts")
public class Receipt {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Setter
    @Column(name = "store_name")
    private String storeName;
    @Setter
    @Column(name = "receipt_date")
    private LocalDate receiptDate;
    @Setter
    @Column(name = "total_amount")
    private BigDecimal totalAmount;
    @Setter
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnore
    private User user;
    @Setter
    @OneToMany(
            mappedBy = "receipt",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<ReceiptItem> items = new ArrayList<>();
    public void addItem(ReceiptItem item) {
        items.add(item);
        item.setReceipt(this);
    }
    public void removeItem(ReceiptItem item) {
        items.remove(item);
        item.setReceipt(null);
    }
}