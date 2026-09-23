package com.backend.budgetservice.budget;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/budget")
public class BudgetController {

    private final BudgetService budgetService;

    public BudgetController(BudgetService budgetService) {
        this.budgetService = budgetService;
    }

    @GetMapping("/{userId}")
    public ResponseEntity<BudgetResponse> getBudget(
            @PathVariable Long userId
    ) {
        return budgetService.getBudget(userId)
                .map(budget -> ResponseEntity.ok(
                        new BudgetResponse(
                                budget.getId(),
                                budget.getUserId(),
                                budget.getAmount()
                        )
                ))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{userId}/summary")
    public ResponseEntity<BudgetSummary> getBudgetSummary(
            @PathVariable Long userId
    ) {
        return ResponseEntity.ok(
                budgetService.getBudgetSummary(userId)
        );
    }

    @PostMapping("/{userId}")
    public ResponseEntity<BudgetResponse> createOrUpdateBudget(
            @PathVariable Long userId,
            @RequestBody BudgetRequest request
    ) {
        Budget budget = budgetService.createOrUpdateBudget(
                userId,
                request.getAmount()
        );

        return ResponseEntity.ok(
                new BudgetResponse(
                        budget.getId(),
                        budget.getUserId(),
                        budget.getAmount()
                )
        );
    }

    @GetMapping("/{userId}/fixed-expenses")
    public ResponseEntity<List<FixedExpense>> getFixedExpenses(
            @PathVariable Long userId
    ) {
        return ResponseEntity.ok(
                budgetService.getFixedExpenses(userId)
        );
    }

    @PostMapping("/{userId}/fixed-expenses")
    public ResponseEntity<FixedExpense> addFixedExpense(
            @PathVariable Long userId,
            @RequestBody FixedExpenseRequest request
    ) {
        FixedExpense fixedExpense =
                budgetService.addFixedExpense(
                        userId,
                        request.getAmount(),
                        request.getCategory()
                );

        return ResponseEntity.ok(fixedExpense);
    }

    @DeleteMapping("/{userId}/fixed-expenses/{expenseId}")
    public ResponseEntity<Void> deleteFixedExpense(
            @PathVariable Long userId,
            @PathVariable Long expenseId
    ) {
        budgetService.deleteFixedExpense(userId, expenseId);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{userId}/history")
    public ResponseEntity<List<BudgetHistory>> getBudgetHistory(
            @PathVariable Long userId
    ) {
        return ResponseEntity.ok(
                budgetService.getBudgetHistory(userId)
        );
    }

    @GetMapping("/{userId}/history/{year}/{month}")
    public ResponseEntity<BudgetHistory> getBudgetHistoryForMonth(
            @PathVariable Long userId,
            @PathVariable int year,
            @PathVariable int month
    ) {
        return budgetService.getBudgetHistoryForMonth(
                        userId,
                        year,
                        month
                )
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    public static class BudgetRequest {

        private BigDecimal amount;

        public BudgetRequest() {
        }

        public BigDecimal getAmount() {
            return amount;
        }

        public void setAmount(BigDecimal amount) {
            this.amount = amount;
        }
    }

    public static class FixedExpenseRequest {

        private BigDecimal amount;
        private String category;

        public FixedExpenseRequest() {
        }

        public String getCategory() {
            return category;
        }

        public void setCategory(String category) {
            this.category = category;
        }

        public BigDecimal getAmount() {
            return amount;
        }

        public void setAmount(BigDecimal amount) {
            this.amount = amount;
        }
    }
}

