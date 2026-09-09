package com.backend.budgetservice.budget;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/budget")
@CrossOrigin(origins = "http://localhost:5173")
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
}