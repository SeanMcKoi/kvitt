import { useEffect, useState } from "react";

import type { User } from "../types/auth";
import {
    getBudget,
    saveBudget,
    getBudgetSummary,
} from "../services/budgetService";

interface BudgetPageProps {
    user: User;
    token: string;
}

export default function BudgetPage({
                                       user,
                                       token,
                                   }: BudgetPageProps) {

    const [amount, setAmount] = useState("");

    const [savedAmount, setSavedAmount] =
        useState<number | null>(null);

    const [spent, setSpent] =
        useState<number | null>(null);

    const [remaining, setRemaining] =
        useState<number | null>(null);

    const [percentageUsed, setPercentageUsed] =
        useState<number | null>(null);

    const [isLoading, setIsLoading] =
        useState(true);

    const [isSaving, setIsSaving] =
        useState(false);

    const [error, setError] =
        useState("");

    async function loadBudget() {
        try {
            setError("");

            const budget =
                await getBudget(
                    user.id,
                    token
                );

            if (budget) {
                setSavedAmount(
                    budget.amount
                );

                setAmount(
                    budget.amount.toString()
                );
            }

            const summary =
                await getBudgetSummary(
                    user.id,
                    token
                );

            if (summary) {
                setSavedAmount(
                    summary.budget
                );

                setSpent(
                    summary.spent
                );

                setRemaining(
                    summary.remaining
                );

                setPercentageUsed(
                    summary.percentageUsed
                );
            }

        } catch (error) {
            console.error(
                "Error loading budget:",
                error
            );

            setError(
                "Could not load your budget."
            );
        } finally {
            setIsLoading(false);
        }
    }

    useEffect(() => {
        loadBudget();
    }, [user.id, token]);

    async function handleSave() {

        const budgetAmount =
            Number(amount);

        if (
            !amount ||
            isNaN(budgetAmount) ||
            budgetAmount <= 0
        ) {
            setError(
                "Please enter a valid budget amount."
            );
            return;
        }

        try {
            setError("");
            setIsSaving(true);

            await saveBudget(
                user.id,
                budgetAmount,
                token
            );


            await loadBudget();

        } catch (error) {
            console.error(
                "Error saving budget:",
                error
            );

            setError(
                "Could not save your budget."
            );
        } finally {
            setIsSaving(false);
        }
    }

    function formatAmount(
        value: number
    ) {
        return value.toLocaleString(
            "no-NO",
            {
                minimumFractionDigits: 2,
                maximumFractionDigits: 2,
            }
        );
    }

    if (isLoading) {
        return (
            <main className="min-h-full rounded-3xl bg-white px-6 py-8 shadow-sm sm:px-8">
                <p className="text-gray-500">
                    Loading budget...
                </p>
            </main>
        );
    }

    return (
        <main className="min-h-full rounded-3xl bg-white px-6 py-8 shadow-sm sm:px-8">

            <header className="mb-8">
                <h1 className="text-3xl font-bold tracking-tight text-gray-900">
                    Monthly Budget
                </h1>

                <p className="mt-1 text-gray-500">
                    Set your monthly spending budget.
                </p>
            </header>

            <section className="max-w-xl rounded-2xl bg-gray-50 p-6">

                <label
                    htmlFor="budget"
                    className="mb-2 block text-sm font-medium text-gray-700"
                >
                    Monthly budget
                </label>

                <div className="flex gap-3">

                    <input
                        id="budget"
                        type="number"
                        min="0"
                        step="0.01"
                        value={amount}
                        onChange={(event) =>
                            setAmount(
                                event.target.value
                            )
                        }
                        placeholder="10000"
                        className="flex-1 rounded-lg border border-gray-300 bg-white px-4 py-2 text-gray-900 outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-100"
                    />

                    <span className="flex items-center text-gray-600">
                        kr
                    </span>

                    <button
                        type="button"
                        onClick={handleSave}
                        disabled={isSaving}
                        className="rounded-lg bg-indigo-600 px-5 py-2 font-medium text-white transition hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        {isSaving
                            ? "Saving..."
                            : "Save"}
                    </button>

                </div>

                {error && (
                    <p className="mt-3 text-sm text-red-600">
                        {error}
                    </p>
                )}

            </section>

            {savedAmount !== null && (
                <section className="mt-8 grid max-w-4xl gap-4 sm:grid-cols-2 lg:grid-cols-4">

                    <div className="rounded-2xl border border-gray-200 p-6">
                        <p className="text-sm font-medium text-gray-500">
                            Monthly budget
                        </p>

                        <p className="mt-2 text-2xl font-bold text-gray-900">
                            {formatAmount(savedAmount)} kr
                        </p>
                    </div>

                    <div className="rounded-2xl border border-gray-200 p-6">
                        <p className="text-sm font-medium text-gray-500">
                            Spent this month
                        </p>

                        <p className="mt-2 text-2xl font-bold text-gray-900">
                            {spent !== null
                                ? `${formatAmount(spent)} kr`
                                : "0,00 kr"}
                        </p>
                    </div>

                    <div className="rounded-2xl border border-gray-200 p-6">
                        <p className="text-sm font-medium text-gray-500">
                            Remaining
                        </p>

                        <p className="mt-2 text-2xl font-bold text-gray-900">
                            {remaining !== null
                                ? `${formatAmount(remaining)} kr`
                                : "0,00 kr"}
                        </p>
                    </div>

                    <div className="rounded-2xl border border-gray-200 p-6">
                        <p className="text-sm font-medium text-gray-500">
                            Budget used
                        </p>

                        <p className="mt-2 text-2xl font-bold text-gray-900">
                            {percentageUsed !== null
                                ? `${percentageUsed.toFixed(1)} %`
                                : "0,0 %"}
                        </p>
                    </div>

                </section>
            )}

        </main>
    );
}