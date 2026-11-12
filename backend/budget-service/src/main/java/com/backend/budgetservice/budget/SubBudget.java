
package com.backend.budgetservice.budget;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Entity
@Table(name = "sub_budgets")
@NoArgsConstructor
public class SubBudget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Setter
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Setter
    @Column(nullable = false, length = 100)
    private String name;

    @Setter
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Setter
    @Column(nullable = false, length = 20)
    private String color = "#6366F1";

    public SubBudget(Long userId, String name, BigDecimal amount) {
        this.userId = userId;
        this.name = name;
        this.amount = amount;
    }

    public SubBudget(Long userId, String name, BigDecimal amount, String color) {
        this.userId = userId;
        this.name = name;
        this.amount = amount;
        this.color = color;
    }
}
