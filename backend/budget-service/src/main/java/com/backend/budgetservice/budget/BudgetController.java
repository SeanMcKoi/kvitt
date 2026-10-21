package com.backend.budgetservice.budget;

import com.backend.budgetservice.security.CurrentUserId;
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

    @GetMapping("/me")
    public ResponseEntity<BudgetResponse> getBudget(
            @CurrentUserId Long userId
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

    @GetMapping("/me/summary")
    public ResponseEntity<BudgetSummary> getBudgetSummary(
            @CurrentUserId Long userId
    ) {
        return budgetService.getBudgetSummary(userId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/me")
    public ResponseEntity<BudgetResponse> createOrUpdateBudget(
            @CurrentUserId Long userId,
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

    @GetMapping("/me/fixed-expenses")
    public ResponseEntity<List<FixedExpense>> getFixedExpenses(
            @CurrentUserId Long userId
    ) {
        return ResponseEntity.ok(
                budgetService.getFixedExpenses(userId)
        );
    }

    @PostMapping("/me/fixed-expenses")
    public ResponseEntity<FixedExpense> addFixedExpense(
            @CurrentUserId Long userId,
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

    @DeleteMapping("/me/fixed-expenses/{expenseId}")
    public ResponseEntity<Void> deleteFixedExpense(
            @CurrentUserId Long userId,
            @PathVariable Long expenseId
    ) {
        budgetService.deleteFixedExpense(userId, expenseId);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me/history")
    public ResponseEntity<List<BudgetHistory>> getBudgetHistory(
            @CurrentUserId Long userId
    ) {
        return ResponseEntity.ok(
                budgetService.getBudgetHistory(userId)
        );
    }

    @GetMapping("/me/history/{year}/{month}")
    public ResponseEntity<BudgetHistory> getBudgetHistoryForMonth(
            @CurrentUserId Long userId,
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

