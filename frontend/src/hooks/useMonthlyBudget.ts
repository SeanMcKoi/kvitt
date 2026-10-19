import { useEffect, useState } from "react";

import { getBudgetHistory, getBudgetSummary } from "../services/budgetService";
import { toIsoDate } from "../utils/period";

export function useMonthlyBudget(
    userId: number,
    token: string
) {
    const [budgets, setBudgets] =
        useState<Map<string, number>>(() => new Map());

    useEffect(() => {
        let isActive = true;

        Promise.all([
            getBudgetHistory(userId, token),
            getBudgetSummary(userId, token),
        ])
            .then(([history, current]) => {
                if (!isActive) {
                    return;
                }

                const next = new Map<string, number>();

                for (const month of history) {
                    const key = `${month.year}-${String(month.month).padStart(2, "0")}`;
                    next.set(key, month.budgetAmount - month.fixedExpenses);
                }

                if (current && current.budget > 0) {
                    next.set(
                        toIsoDate(new Date()).slice(0, 7),
                        current.budget - current.fixedExpenses
                    );
                }

                setBudgets(next);
            })
            .catch((error) => {
                console.warn(
                    "Budget not available for analytics:",
                    error
                );
            });

        return () => {
            isActive = false;
        };
    }, [userId, token]);

    return budgets;
}
