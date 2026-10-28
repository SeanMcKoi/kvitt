import { useEffect, useState } from "react";

import type { User } from "../types/auth";
import {
    getBudget,
    saveBudget,
    getBudgetSummary,
    getFixedExpenses,
    addFixedExpense,
    deleteFixedExpense,
    getBudgetHistory,
    getSubBudgets,
    createSubBudget,
    updateSubBudget,
    deleteSubBudget,
    getMerchantMappings,
    getSubBudgetUsage,
    saveMerchantMapping,
    deleteMerchantMapping,
    type FixedExpense,
    type BudgetHistory,
    type SubBudget,
    type MerchantBudgetMapping,
} from "../services/budgetService";


interface BudgetPageProps {
    user: User;
    token: string;
}


const FIXED_EXPENSE_CATEGORIES = [
    "Rent",
    "Electricity",
    "Mobile",
    "Internet",
    "Insurance",
    "Streaming",
    "Hobby Membership",
    "Other",
];


function getCategoryLabel(category: string) {
    return category;
}

const CATEGORY_COLORS: Record<string, string> = {
    Rent: "bg-indigo-500",
    Mobile: "bg-blue-500",
    Internet: "bg-cyan-500",
    Insurance: "bg-amber-500",
    Streaming: "bg-purple-500",
    Other: "bg-gray-400",
};

function getCategoryColor(category: string) {
    return CATEGORY_COLORS[getCategoryLabel(category)] ?? "bg-gray-400";
}

const MONTH_NAMES = [
    "January",
    "February",
    "March",
    "April",
    "May",
    "June",
    "July",
    "August",
    "September",
    "October",
    "November",
    "December",
];

export default function BudgetPage({
                                       user,
                                       token,
                                   }: BudgetPageProps) {
    const [amount, setAmount] = useState("");
    const [savedAmount, setSavedAmount] =
        useState<number | null>(null);
    const [spent, setSpent] =
        useState<number | null>(null);
    const [fixedExpenses, setFixedExpenses] =
        useState<FixedExpense[]>([]);
    const [remaining, setRemaining] =
        useState<number | null>(null);
    const [percentageUsed, setPercentageUsed] =
        useState<number | null>(null);

    const [budgetHistory, setBudgetHistory] =
        useState<BudgetHistory[]>([]);
    const [selectedHistory, setSelectedHistory] =
        useState<BudgetHistory | null>(null);


    const [subBudgets, setSubBudgets] = useState<SubBudget[]>([]);
    const [merchantMappings, setMerchantMappings] =
        useState<MerchantBudgetMapping[]>([]);
    const [subBudgetUsage, setSubBudgetUsage] =
        useState<Record<string, number>>({});

    const [subBudgetName, setSubBudgetName] = useState("");
    const [subBudgetAmount, setSubBudgetAmount] = useState("");
    const [editingSubBudgetId, setEditingSubBudgetId] =
        useState<number | null>(null);
    const [selectedStore, setSelectedStore] = useState("");
    const [selectedSubBudgetId, setSelectedSubBudgetId] = useState("");
    const [isSavingSubBudget, setIsSavingSubBudget] = useState(false);
    const [isSavingMapping, setIsSavingMapping] = useState(false);


    const [fixedExpenseAmount, setFixedExpenseAmount] =
        useState("");
    const [fixedExpenseCategory, setFixedExpenseCategory] =
        useState(FIXED_EXPENSE_CATEGORIES[0]);

    const [isLoading, setIsLoading] =
        useState(true);
    const [isSaving, setIsSaving] =
        useState(false);
    const [isAddingExpense, setIsAddingExpense] =
        useState(false);
    const [error, setError] =
        useState("");

    useEffect(() => {
        let cancelled = false;


        async function loadBudget() {
            try {
                const [
                    budget,
                    summary,
                    expenses,
                    history,
                    loadedSubBudgets,
                    loadedMappings,
                    loadedSubBudgetUsage,
                ] = await Promise.all([
                    getBudget(user.id, token),
                    getBudgetSummary(user.id, token),
                    getFixedExpenses(user.id, token),
                    getBudgetHistory(user.id, token),
                    getSubBudgets(user.id, token),
                    getMerchantMappings(user.id, token),
                    getSubBudgetUsage(user.id, token),
                ]);

                if (cancelled) {
                    return;
                }

                setSubBudgetUsage(loadedSubBudgetUsage);

                if (budget) {
                    setSavedAmount(budget.amount);
                    setAmount(budget.amount.toString());
                } else {
                    setSavedAmount(null);
                    setAmount("");
                }

                if (summary) {
                    setSavedAmount(summary.budget);
                    setSpent(summary.spent);
                    setRemaining(summary.remaining);
                    setPercentageUsed(summary.percentageUsed);
                } else {
                    setSpent(null);
                    setRemaining(null);
                    setPercentageUsed(null);
                }

                setFixedExpenses(expenses);
                setBudgetHistory(history);
                setSubBudgets(loadedSubBudgets);
                setMerchantMappings(loadedMappings);
                setError("");
            } catch (error) {
                if (cancelled) {
                    return;
                }

                console.error(
                    "Error loading budget:",
                    error
                );

                setError(
                    "Could not load your budget."
                );
            } finally {
                if (!cancelled) {
                    setIsLoading(false);
                }
            }
        }

        void loadBudget();

        return () => {
            cancelled = true;
        };
    }, [user.id, token]);


    async function refreshBudget() {
        const [
            budget,
            summary,
            expenses,
            history,
            loadedSubBudgets,
            loadedMappings,
            loadedSubBudgetUsage,
        ] = await Promise.all([
            getBudget(user.id, token),
            getBudgetSummary(user.id, token),
            getFixedExpenses(user.id, token),
            getBudgetHistory(user.id, token),
            getSubBudgets(user.id, token),
            getMerchantMappings(user.id, token),
            getSubBudgetUsage(user.id, token),
        ]);

        if (budget) {
            setSavedAmount(budget.amount);
            setAmount(budget.amount.toString());
        } else {
            setSavedAmount(null);
            setAmount("");
        }

        if (summary) {
            setSavedAmount(summary.budget);
            setSpent(summary.spent);
            setRemaining(summary.remaining);
            setPercentageUsed(summary.percentageUsed);
        } else {
            setSpent(null);
            setRemaining(null);
            setPercentageUsed(null);
        }

        setFixedExpenses(expenses);
        setBudgetHistory(history);
        setSubBudgets(loadedSubBudgets);
        setMerchantMappings(loadedMappings);
        setSubBudgetUsage(loadedSubBudgetUsage);
    }


    async function handleSaveSubBudget() {
        const parsedAmount = Number(subBudgetAmount);
        if (!subBudgetName.trim() || !subBudgetAmount || !Number.isFinite(parsedAmount) || parsedAmount <= 0) {
            setError("Enter a sub-budget name and a valid amount greater than zero.");
            return;
        }
        try {
            setError("");
            setIsSavingSubBudget(true);
            if (editingSubBudgetId !== null) {
                await updateSubBudget(user.id, editingSubBudgetId, subBudgetName.trim(), parsedAmount, token);
            } else {
                await createSubBudget(user.id, subBudgetName.trim(), parsedAmount, token);
            }
            setSubBudgetName("");
            setSubBudgetAmount("");
            setEditingSubBudgetId(null);
            await refreshBudget();
        } catch (error) {
            console.error("Error saving sub-budget:", error);
            setError("Could not save the sub-budget.");
        } finally {
            setIsSavingSubBudget(false);
        }
    }

    function startEditingSubBudget(subBudget: SubBudget) {
        setEditingSubBudgetId(subBudget.id);
        setSubBudgetName(subBudget.name);
        setSubBudgetAmount(String(subBudget.amount));
    }

    async function handleDeleteSubBudget(subBudgetId: number) {
        try {
            setError("");
            await deleteSubBudget(user.id, subBudgetId, token);
            if (String(subBudgetId) === selectedSubBudgetId) setSelectedSubBudgetId("");
            await refreshBudget();
        } catch (error) {
            console.error("Error deleting sub-budget:", error);
            setError("Could not delete the sub-budget. Remove any store mappings linked to it first, then try again.");
        }
    }

    async function handleSaveMapping() {
        const parsedSubBudgetId = Number(selectedSubBudgetId);
        if (!selectedStore.trim() || !selectedSubBudgetId || !Number.isFinite(parsedSubBudgetId)) {
            setError("Enter a store name and choose a sub-budget.");
            return;
        }
        try {
            setError("");
            setIsSavingMapping(true);
            await saveMerchantMapping(user.id, selectedStore.trim(), parsedSubBudgetId, token);
            setSelectedStore("");
            setSelectedSubBudgetId("");
            await refreshBudget();
        } catch (error) {
            console.error("Error saving store mapping:", error);
            setError("Could not save the store mapping.");
        } finally {
            setIsSavingMapping(false);
        }
    }

    async function handleDeleteMapping(storeName: string) {
        try {
            setError("");
            await deleteMerchantMapping(user.id, storeName, token);
            await refreshBudget();
        } catch (error) {
            console.error("Error deleting store mapping:", error);
            setError("Could not delete the store mapping.");
        }
    }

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

            await refreshBudget();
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

    async function handleAddFixedExpense() {
        const expenseAmount =
            Number(fixedExpenseAmount);

        if (
            !fixedExpenseAmount ||
            isNaN(expenseAmount) ||
            expenseAmount <= 0
        ) {
            setError(
                "Please enter a valid fixed expense amount."
            );
            return;
        }

        if (!fixedExpenseCategory) {
            setError(
                "Please choose a category."
            );
            return;
        }

        try {
            setError("");
            setIsAddingExpense(true);

            await addFixedExpense(
                user.id,
                expenseAmount,
                fixedExpenseCategory,
                token
            );

            setFixedExpenseAmount("");
            setFixedExpenseCategory(
                FIXED_EXPENSE_CATEGORIES[0]
            );

            await refreshBudget();
        } catch (error) {
            console.error(
                "Error adding fixed expense:",
                error
            );

            setError(
                "Could not add the fixed expense."
            );
        } finally {
            setIsAddingExpense(false);
        }
    }

    async function handleDeleteFixedExpense(
        expenseId: number
    ) {
        try {
            setError("");

            await deleteFixedExpense(
                user.id,
                expenseId,
                token
            );

            await refreshBudget();
        } catch (error) {
            console.error(
                "Error deleting fixed expense:",
                error
            );

            setError(
                "Could not delete the fixed expense."
            );
        }
    }

    function formatAmount(
        value: number
    ) {
        return value.toLocaleString(
            "en-GB",
            {
                minimumFractionDigits: 2,
                maximumFractionDigits: 2,
            }
        );
    }

    function formatHistoryMonth(
        history: BudgetHistory
    ) {
        return `${MONTH_NAMES[history.month - 1]} ${history.year}`;
    }

    function getTotalFixedExpenses() {
        return fixedExpenses.reduce(
            (total, expense) =>
                total + expense.amount,
            0
        );
    }

    function getCategoryAmount(
        category: string
    ) {
        return fixedExpenses
            .filter(
                (expense) =>
                    getCategoryLabel(expense.category) ===
                    getCategoryLabel(category)
            )
            .reduce(
                (total, expense) =>
                    total + expense.amount,
                0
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

    const totalFixedExpenses =
        getTotalFixedExpenses();

    const budgetForChart =
        savedAmount !== null && savedAmount > 0
            ? savedAmount
            : 1;

    const fixedExpensePercentage =
        Math.min(
            (totalFixedExpenses / budgetForChart) * 100,
            100
        );

    const spentPercentage =
        spent !== null
            ? Math.min(
                (spent / budgetForChart) * 100,
                Math.max(
                    100 - fixedExpensePercentage,
                    0
                )
            )
            : 0;

    return (
        <main className="min-h-full rounded-3xl bg-white px-6 py-8 shadow-sm sm:px-8">

            <header className="mb-8 flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">

                <div>
                    <h1 className="text-3xl font-bold tracking-tight text-gray-900">
                        Monthly Budget
                    </h1>

                    <p className="mt-1 text-gray-500">
                        Set your monthly spending budget and manage your fixed expenses.
                    </p>
                </div>

                {budgetHistory.length > 0 && (
                    <div className="w-fit rounded-xl border border-gray-200 bg-gray-50 px-4 py-3 sm:ml-auto">
                        <label
                            htmlFor="budget-history"
                            className="mb-1 block text-xs font-medium text-gray-500"
                        >
                            Budget history
                        </label>

                        <select
                            id="budget-history"
                            value={
                                selectedHistory
                                    ? selectedHistory.id
                                    : ""
                            }
                            onChange={(event) => {
                                const history =
                                    budgetHistory.find(
                                        (item) =>
                                            item.id ===
                                            Number(
                                                event.target.value
                                            )
                                    );

                                setSelectedHistory(
                                    history ?? null
                                );
                            }}
                            className="min-w-48 rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm text-gray-900 outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-100"
                        >
                            <option value="">
                                Select a month
                            </option>

                            {budgetHistory.map(
                                (history) => (
                                    <option
                                        key={history.id}
                                        value={history.id}
                                    >
                                        {formatHistoryMonth(
                                            history
                                        )}
                                    </option>
                                )
                            )}
                        </select>
                    </div>
                )}

            </header>

            {selectedHistory && (
                <section className="mb-8 max-w-5xl rounded-2xl border border-gray-200 bg-gray-50 p-4">

                    <div className="mb-3 flex items-center justify-between">

                        <h2 className="text-sm font-semibold text-gray-900">
                            {formatHistoryMonth(
                                selectedHistory
                            )}
                        </h2>

                        <button
                            type="button"
                            onClick={() =>
                                setSelectedHistory(null)
                            }
                            className="text-xs font-medium text-gray-500 hover:text-gray-700"
                        >
                            Close
                        </button>

                    </div>

                    <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">

                        <div className="rounded-xl bg-white p-4">
                            <p className="text-xs font-medium text-gray-500">
                                Budget
                            </p>

                            <p className="mt-1 text-lg font-bold text-gray-900">
                                {formatAmount(
                                    selectedHistory.budgetAmount
                                )}{" "}
                                kr
                            </p>
                        </div>

                        <div className="rounded-xl bg-white p-4">
                            <p className="text-xs font-medium text-gray-500">
                                Spent
                            </p>

                            <p className="mt-1 text-lg font-bold text-gray-900">
                                {formatAmount(
                                    selectedHistory.spent
                                )}{" "}
                                kr
                            </p>
                        </div>

                        <div className="rounded-xl bg-white p-4">
                            <p className="text-xs font-medium text-gray-500">
                                Fixed expenses
                            </p>

                            <p className="mt-1 text-lg font-bold text-gray-900">
                                {formatAmount(
                                    selectedHistory.fixedExpenses
                                )}{" "}
                                kr
                            </p>
                        </div>

                        <div className="rounded-xl bg-white p-4">
                            <p className="text-xs font-medium text-gray-500">
                                Total used
                            </p>

                            <p className="mt-1 text-lg font-bold text-gray-900">
                                {formatAmount(
                                    selectedHistory.totalUsed
                                )}{" "}
                                kr
                            </p>
                        </div>

                        <div className="rounded-xl bg-white p-4">
                            <p className="text-xs font-medium text-gray-500">
                                Remaining
                            </p>

                            <p
                                className={`mt-1 text-lg font-bold ${
                                    selectedHistory.remaining < 0
                                        ? "text-red-600"
                                        : "text-gray-900"
                                }`}
                            >
                                {formatAmount(
                                    selectedHistory.remaining
                                )}{" "}
                                kr
                            </p>
                        </div>

                    </div>

                </section>
            )}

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

            </section>

            {savedAmount !== null && (
                <>
                    <section className="mt-8 grid max-w-5xl gap-4 sm:grid-cols-2 lg:grid-cols-5">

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
                                Fixed expenses
                            </p>

                            <p className="mt-2 text-2xl font-bold text-gray-900">
                                {formatAmount(totalFixedExpenses)} kr
                            </p>
                        </div>

                        <div className="rounded-2xl border border-gray-200 p-6">
                            <p className="text-sm font-medium text-gray-500">
                                Spent this month
                            </p>

                            <p className="mt-2 text-2xl font-bold text-gray-900">
                                {spent !== null
                                    ? `${formatAmount(spent)} kr`
                                    : "0.00 kr"}
                            </p>
                        </div>

                        <div className="rounded-2xl border border-gray-200 p-6">
                            <p className="text-sm font-medium text-gray-500">
                                Remaining
                            </p>

                            <p
                                className={`mt-2 text-2xl font-bold ${
                                    remaining !== null &&
                                    remaining < 0
                                        ? "text-red-600"
                                        : "text-gray-900"
                                }`}
                            >
                                {remaining !== null
                                    ? `${formatAmount(remaining)} kr`
                                    : "0.00 kr"}
                            </p>
                        </div>

                        <div className="rounded-2xl border border-gray-200 p-6">
                            <p className="text-sm font-medium text-gray-500">
                                Budget used
                            </p>

                            <p
                                className={`mt-2 text-2xl font-bold ${
                                    percentageUsed !== null &&
                                    percentageUsed > 100
                                        ? "text-red-600"
                                        : "text-gray-900"
                                }`}
                            >
                                {percentageUsed !== null
                                    ? `${percentageUsed.toFixed(1)} %`
                                    : "0.0%"}
                            </p>
                        </div>

                    </section>

                    <section className="mt-8 max-w-5xl rounded-2xl border border-gray-200 p-6">

                        <div className="mb-5">
                            <h2 className="text-xl font-semibold text-gray-900">
                                Budget overview
                            </h2>

                            <p className="mt-1 text-sm text-gray-500">
                                Fixed expenses and this month&apos;s spending compared with your budget.
                            </p>
                        </div>

                        <div className="h-8 w-full overflow-hidden rounded-full bg-gray-100">

                            <div className="flex h-full">

                                {fixedExpenses.map((expense) => {
                                    const width =
                                        (expense.amount / budgetForChart) * 100;

                                    return (
                                        <div
                                            key={expense.id}
                                            title={`${getCategoryLabel(expense.category)}: ${formatAmount(expense.amount)} kr`}
                                            className={`${getCategoryColor(expense.category)} h-full`}
                                            style={{
                                                width: `${Math.min(width, 100)}%`,
                                            }}
                                        />
                                    );
                                })}

                                <div
                                    className="h-full bg-gray-800"
                                    style={{
                                        width: `${spentPercentage}%`,
                                    }}
                                    title={`Spent: ${
                                        spent !== null
                                            ? formatAmount(spent)
                                            : "0,00"
                                    } kr`}
                                />

                            </div>

                        </div>

                        <div className="mt-4 flex flex-wrap gap-x-5 gap-y-2 text-sm text-gray-600">

                            {FIXED_EXPENSE_CATEGORIES.map(
                                (category) => {
                                    const categoryAmount =
                                        getCategoryAmount(category);

                                    if (categoryAmount === 0) {
                                        return null;
                                    }

                                    return (
                                        <div
                                            key={category}
                                            className="flex items-center gap-2"
                                        >
                                            <span
                                                className={`h-3 w-3 rounded-full ${
                                                    getCategoryColor(category)
                                                }`}
                                            />

                                            <span>
                                                {getCategoryLabel(category)}:{" "}
                                                {formatAmount(
                                                    categoryAmount
                                                )}{" "}
                                                kr
                                            </span>
                                        </div>
                                    );
                                }
                            )}

                            {spent !== null && spent > 0 && (
                                <div className="flex items-center gap-2">
                                    <span className="h-3 w-3 rounded-full bg-gray-800" />

                                    <span>
                                        Spent: {formatAmount(spent)} kr
                                    </span>
                                </div>
                            )}

                            <div className="flex items-center gap-2">
                                <span className="h-3 w-3 rounded-full border border-gray-300 bg-gray-100" />

                                <span>
                                    Remaining
                                </span>
                            </div>

                        </div>

                    </section>

                    <section className="mt-8 grid max-w-5xl gap-6 lg:grid-cols-2">

                        <div className="rounded-2xl bg-gray-50 p-6">

                            <h2 className="text-xl font-semibold text-gray-900">
                                Add fixed expense
                            </h2>

                            <p className="mt-1 text-sm text-gray-500">
                                Add a monthly expense that will automatically count against your budget.
                            </p>

                            <div className="mt-5 space-y-4">

                                <div>
                                    <label
                                        htmlFor="fixed-expense-amount"
                                        className="mb-2 block text-sm font-medium text-gray-700"
                                    >
                                        Amount
                                    </label>

                                    <div className="flex gap-3">

                                        <input
                                            id="fixed-expense-amount"
                                            type="number"
                                            min="0"
                                            step="0.01"
                                            value={fixedExpenseAmount}
                                            onChange={(event) =>
                                                setFixedExpenseAmount(
                                                    event.target.value
                                                )
                                            }
                                            placeholder="799"
                                            className="flex-1 rounded-lg border border-gray-300 bg-white px-4 py-2 text-gray-900 outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-100"
                                        />

                                        <span className="flex items-center text-gray-600">
                                            kr
                                        </span>

                                    </div>
                                </div>

                                <div>
                                    <label
                                        htmlFor="fixed-expense-category"
                                        className="mb-2 block text-sm font-medium text-gray-700"
                                    >
                                        Category
                                    </label>

                                    <select
                                        id="fixed-expense-category"
                                        value={fixedExpenseCategory}
                                        onChange={(event) =>
                                            setFixedExpenseCategory(
                                                event.target.value
                                            )
                                        }
                                        className="w-full rounded-lg border border-gray-300 bg-white px-4 py-2 text-gray-900 outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-100"
                                    >
                                        {FIXED_EXPENSE_CATEGORIES.map(
                                            (category) => (
                                                <option
                                                    key={category}
                                                    value={category}
                                                >
                                                    {getCategoryLabel(category)}
                                                </option>
                                            )
                                        )}
                                    </select>
                                </div>

                                <button
                                    type="button"
                                    onClick={handleAddFixedExpense}
                                    disabled={isAddingExpense}
                                    className="w-full rounded-lg bg-indigo-600 px-5 py-2.5 font-medium text-white transition hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-50"
                                >
                                    {isAddingExpense
                                        ? "Adding..."
                                        : "Add fixed expense"}
                                </button>

                            </div>

                        </div>

                        <div className="rounded-2xl border border-gray-200 p-6">

                            <h2 className="text-xl font-semibold text-gray-900">
                                Fixed expenses
                            </h2>

                            <p className="mt-1 text-sm text-gray-500">
                                Your monthly fixed expenses.
                            </p>

                            <div className="mt-5 space-y-3">

                                {fixedExpenses.length === 0 ? (
                                    <p className="text-sm text-gray-500">
                                        No fixed expenses added yet.
                                    </p>
                                ) : (
                                    fixedExpenses.map(
                                        (expense) => (
                                            <div
                                                key={expense.id}
                                                className="flex items-center justify-between rounded-xl border border-gray-200 bg-white px-4 py-3"
                                            >
                                                <div className="flex items-center gap-3">

                                                    <span
                                                        className={`h-3 w-3 rounded-full ${getCategoryColor(expense.category)}`}
                                                    />

                                                    <div>
                                                        <p className="font-medium text-gray-900">
                                                            {getCategoryLabel(expense.category)}
                                                        </p>

                                                        <p className="text-sm text-gray-500">
                                                            {formatAmount(
                                                                expense.amount
                                                            )}{" "}
                                                            kr / month
                                                        </p>
                                                    </div>

                                                </div>

                                                <button
                                                    type="button"
                                                    onClick={() =>
                                                        handleDeleteFixedExpense(
                                                            expense.id
                                                        )
                                                    }
                                                    className="text-sm font-medium text-red-600 hover:text-red-700"
                                                >
                                                    Delete
                                                </button>

                                            </div>
                                        )
                                    )
                                )}

                            </div>

                        </div>

                    </section>
                </>
            )}


            <section className="mt-8 max-w-5xl rounded-2xl border border-gray-200 p-6">
                <div className="mb-5">
                    <h2 className="text-xl font-semibold text-gray-900">Sub-budgets</h2>
                    <p className="mt-1 text-sm text-gray-500">Split your monthly budget into categories. Amounts are the limits you assign to each category.</p>
                </div>

                <form className="grid gap-3 sm:grid-cols-[1fr_160px_auto_auto]" onSubmit={(event) => { event.preventDefault(); void handleSaveSubBudget(); }}>
                    <input aria-label="Sub-budget name" value={subBudgetName} onChange={(event) => setSubBudgetName(event.target.value)} placeholder="e.g. Groceries" className="min-w-0 rounded-lg border border-gray-300 px-4 py-2 outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-100" />
                    <input aria-label="Sub-budget amount" type="number" min="0.01" step="0.01" value={subBudgetAmount} onChange={(event) => setSubBudgetAmount(event.target.value)} placeholder="Amount (kr)" className="min-w-0 rounded-lg border border-gray-300 px-4 py-2 outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-100" />
                    <button type="submit" disabled={isSavingSubBudget} className="rounded-lg bg-indigo-600 px-4 py-2 font-medium text-white hover:bg-indigo-700 disabled:opacity-50">{isSavingSubBudget ? "Saving..." : editingSubBudgetId !== null ? "Update" : "Add category"}</button>
                    {editingSubBudgetId !== null && <button type="button" onClick={() => { setEditingSubBudgetId(null); setSubBudgetName(""); setSubBudgetAmount(""); }} className="rounded-lg border border-gray-300 px-4 py-2 font-medium text-gray-700 hover:bg-gray-50">Cancel</button>}
                </form>


                <div className="mt-5 space-y-3">
                    {subBudgets.length === 0 ? (
                        <p className="text-sm text-gray-500">
                            No sub-budgets yet. Add one above.
                        </p>
                    ) : (
                        subBudgets.map((subBudget) => {
                            const used =
                                subBudgetUsage[String(subBudget.id)] ?? 0;
                            const remaining = subBudget.amount - used;

                            return (
                                <div
                                    key={subBudget.id}
                                    className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-gray-200 p-4"
                                >
                                    <div>
                                        <p className="font-medium text-gray-900">
                                            {subBudget.name}
                                        </p>

                                        <p className="text-sm text-gray-500">
                                            Tildelt: {formatAmount(subBudget.amount)} kr
                                        </p>

                                        <p className="text-sm text-gray-600">
                                            Brukt denne måneden: {formatAmount(used)} kr
                                        </p>

                                        <p className="text-sm font-medium text-gray-900">
                                            {remaining >= 0
                                                ? `${formatAmount(remaining)} kr igjen`
                                                : `${formatAmount(Math.abs(remaining))} kr over budsjettet`}
                                        </p>
                                    </div>

                                    <div className="flex gap-2">
                                        <button
                                            type="button"
                                            onClick={() => startEditingSubBudget(subBudget)}
                                            className="rounded-lg border border-gray-300 px-3 py-1.5 text-sm font-medium text-gray-700 hover:bg-gray-50"
                                        >
                                            Edit
                                        </button>

                                        <button
                                            type="button"
                                            onClick={() => void handleDeleteSubBudget(subBudget.id)}
                                            className="rounded-lg px-3 py-1.5 text-sm font-medium text-red-600 hover:bg-red-50"
                                        >
                                            Delete
                                        </button>
                                    </div>
                                </div>
                            );
                        })
                    )}
                </div>

                {savedAmount !== null && <p className="mt-4 text-sm text-gray-500">Total assigned to sub-budgets: <span className="font-semibold text-gray-800">{formatAmount(subBudgets.reduce((sum, item) => sum + item.amount, 0))} kr</span>. Unassigned budget: <span className="font-semibold text-gray-800">{formatAmount(savedAmount - totalFixedExpenses - subBudgets.reduce((sum, item) => sum + item.amount, 0))} kr</span> (monthly budget minus fixed expenses and assigned sub-budgets).</p>}
            </section>

            <section className="mt-8 grid max-w-5xl gap-6 lg:grid-cols-2">
                <div className="rounded-2xl border border-gray-200 p-6">
                    <h2 className="text-xl font-semibold text-gray-900">Store-to-category mapping</h2>
                    <p className="mt-1 text-sm text-gray-500">Choose which sub-budget purchases from a store should be associated with.</p>
                    <form className="mt-5 space-y-3" onSubmit={(event) => { event.preventDefault(); void handleSaveMapping(); }}>
                        <div><label htmlFor="mapping-store" className="mb-1 block text-sm font-medium text-gray-700">Store name</label><input id="mapping-store" value={selectedStore} onChange={(event) => setSelectedStore(event.target.value)} placeholder="e.g. KIWI" className="w-full rounded-lg border border-gray-300 px-4 py-2 outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-100" /></div>
                        <div><label htmlFor="mapping-sub-budget" className="mb-1 block text-sm font-medium text-gray-700">Sub-budget</label><select id="mapping-sub-budget" value={selectedSubBudgetId} onChange={(event) => setSelectedSubBudgetId(event.target.value)} className="w-full rounded-lg border border-gray-300 bg-white px-4 py-2 outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-100"><option value="">Choose category</option>{subBudgets.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select></div>
                        <button type="submit" disabled={isSavingMapping || subBudgets.length === 0} className="w-full rounded-lg bg-indigo-600 px-4 py-2.5 font-medium text-white hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-50">{isSavingMapping ? "Saving..." : "Save store mapping"}</button>
                    </form>
                </div>
                <div className="rounded-2xl border border-gray-200 p-6">
                    <h2 className="text-xl font-semibold text-gray-900">Saved store mappings</h2>
                    <p className="mt-1 text-sm text-gray-500">These mappings are saved for your account.</p>
                    <div className="mt-5 space-y-3">{merchantMappings.length === 0 ? <p className="text-sm text-gray-500">No store mappings saved yet.</p> : merchantMappings.map((mapping) => {
                        const linkedBudget = subBudgets.find((item) => item.id === mapping.subBudgetId);
                        return <div key={mapping.id} className="flex items-center justify-between gap-3 rounded-xl border border-gray-200 px-4 py-3"><div className="min-w-0"><p className="font-medium text-gray-900">{mapping.storeName}</p><p className="text-sm text-gray-500">{linkedBudget?.name ?? "Sub-budget unavailable"}</p></div><button type="button" onClick={() => void handleDeleteMapping(mapping.storeName)} className="shrink-0 text-sm font-medium text-red-600 hover:text-red-700">Delete</button></div>;
                    })}</div>
                </div>
            </section>

            {error && (
                <p className="mt-4 max-w-5xl text-sm text-red-600">
                    {error}
                </p>
            )}

        </main>
    );
}
