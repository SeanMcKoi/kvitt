package com.backend.kvitt.budget;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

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
                                budget.getUser().getId(),
                                budget.getAmount()
                        )
                ))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{userId}/summary")
    public ResponseEntity<BudgetSummary> getBudgetSummary(
            @PathVariable Long userId
    ) {
        return ResponseEntity.ok(
                budgetService.getBudgetSummary(userId)
        );
    }

    @GetMapping("/{userId}/sub-budget-usage")
    public ResponseEntity<Map<Long, BigDecimal>> getSubBudgetUsage(
            @PathVariable Long userId
    ) {
        return ResponseEntity.ok(
                budgetService.getSubBudgetSpendingThisMonth(userId)
        );
    }

    @PostMapping("/{userId}")
    public ResponseEntity<BudgetResponse> createOrUpdateBudget(
            @PathVariable Long userId,
            @RequestBody BudgetRequest request
    ) {
        Budget budget = budgetService.createOrUpdateBudget(
                userId,
                request.amount()
        );

        return ResponseEntity.ok(
                new BudgetResponse(
                        budget.getId(),
                        budget.getUser().getId(),
                        budget.getAmount()
                )
        );
    }

    public record BudgetRequest(BigDecimal amount) {
    }
}
