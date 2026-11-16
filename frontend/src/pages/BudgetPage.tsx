import { useCallback, useEffect, useMemo, useState } from "react";
import type { FormEvent } from "react";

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

interface SubBudgetDraft {
    name: string;
    amount: string;
    color: string;
}

const DEFAULT_COLOR = "#6366F1";

const COLOR_PALETTE = [
    "#6366F1",
    "#3B82F6",
    "#06B6D4",
    "#10B981",
    "#84CC16",
    "#EAB308",
    "#F97316",
    "#EF4444",
    "#EC4899",
    "#A855F7",
    "#8B5CF6",
    "#64748B",
];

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


// Fixed expenses saved before the categories were renamed.
const LEGACY_CATEGORY_LABELS: Record<string, string> = {
    Leie: "Rent",
    Mobil: "Mobile",
    Internett: "Internet",
    Forsikring: "Insurance",
    Strømming: "Streaming",
    Annet: "Other",
};

function getCategoryLabel(category: string) {
    return LEGACY_CATEGORY_LABELS[category] ?? category;
}

const CATEGORY_COLORS: Record<string, string> = {
    Rent: "#6366F1",
    Electricity: "#F59E0B",
    Mobile: "#3B82F6",
    Internet: "#06B6D4",
    Insurance: "#F97316",
    Streaming: "#A855F7",
    "Hobby Membership": "#10B981",
    Other: "#94A3B8",
};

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

function formatAmount(value: number) {
    return value.toLocaleString("en-GB", {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2,
    });
}

function formatHistoryMonth(history: BudgetHistory) {
    return `${MONTH_NAMES[history.month - 1]} ${history.year}`;
}

function getDaysRemainingInMonth() {
    const now = new Date();
    return new Date(now.getFullYear(), now.getMonth() + 1, 0).getDate() -
        now.getDate() + 1;
}

function ColorPalette({
                          selectedColor,
                          onSelect,
                      }: {
    selectedColor: string;
    onSelect: (color: string) => void;
}) {
    return (
        <div className="flex flex-wrap gap-2 rounded-xl border border-slate-200 bg-white p-3 shadow-lg">
            {COLOR_PALETTE.map((color) => (
                <button
                    key={color}
                    type="button"
                    aria-label={`Choose color ${color}`}
                    aria-pressed={selectedColor.toUpperCase() === color}
                    onClick={() => onSelect(color)}
                    className={`h-7 w-7 rounded-full border-2 transition hover:scale-110 ${
                        selectedColor.toUpperCase() === color
                            ? "border-slate-900 ring-2 ring-slate-200"
                            : "border-white"
                    }`}
                    style={{ backgroundColor: color }}
                />
            ))}
        </div>
    );
}

export default function BudgetPage({ token }: BudgetPageProps) {
    const [amount, setAmount] = useState("");
    const [savedAmount, setSavedAmount] = useState<number | null>(null);
    const [spent, setSpent] = useState<number | null>(null);
    const [fixedExpenses, setFixedExpenses] = useState<FixedExpense[]>([]);
    const [remaining, setRemaining] = useState<number | null>(null);
    const [percentageUsed, setPercentageUsed] = useState<number | null>(null);

    const [budgetHistory, setBudgetHistory] = useState<BudgetHistory[]>([]);
    const [selectedHistory, setSelectedHistory] = useState<BudgetHistory | null>(null);

    const [subBudgets, setSubBudgets] = useState<SubBudget[]>([]);
    const [merchantMappings, setMerchantMappings] = useState<MerchantBudgetMapping[]>([]);
    const [subBudgetUsage, setSubBudgetUsage] = useState<Record<string, number>>({});

    const [isEditingSubBudgets, setIsEditingSubBudgets] = useState(false);
    const [subBudgetDrafts, setSubBudgetDrafts] = useState<Record<number, SubBudgetDraft>>({});
    const [isSavingSubBudgetEdits, setIsSavingSubBudgetEdits] = useState(false);

    const [subBudgetName, setSubBudgetName] = useState("");
    const [subBudgetAmount, setSubBudgetAmount] = useState("");
    const [newSubBudgetColor, setNewSubBudgetColor] = useState(DEFAULT_COLOR);
    const [isSavingSubBudget, setIsSavingSubBudget] = useState(false);
    const [openColorPicker, setOpenColorPicker] = useState<string | null>(null);

    const [selectedStore, setSelectedStore] = useState("");
    const [selectedSubBudgetId, setSelectedSubBudgetId] = useState("");
    const [isSavingMapping, setIsSavingMapping] = useState(false);

    const [fixedExpenseAmount, setFixedExpenseAmount] = useState("");
    const [fixedExpenseCategory, setFixedExpenseCategory] = useState(
        FIXED_EXPENSE_CATEGORIES[0],
    );

    const [isLoading, setIsLoading] = useState(true);
    const [isSaving, setIsSaving] = useState(false);
    const [isAddingExpense, setIsAddingExpense] = useState(false);
    const [error, setError] = useState("");
    const [notice, setNotice] = useState("");

    const loadBudgetData = useCallback(async () => {
        const [
            budget,
            summary,
            expenses,
            history,
            loadedSubBudgets,
            loadedMappings,
            loadedSubBudgetUsage,
        ] = await Promise.all([
            getBudget(token),
            getBudgetSummary(token),
            getFixedExpenses(token),
            getBudgetHistory(token),
            getSubBudgets(token),
            getMerchantMappings(token),
            getSubBudgetUsage(token),
        ]);

        if (budget) {
            setSavedAmount(budget.amount);
            setAmount(String(budget.amount));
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
    }, [token]);

    useEffect(() => {
        let cancelled = false;

        async function load() {
            try {
                await loadBudgetData();
                if (!cancelled) {
                    setError("");
                }
            } catch (loadError) {
                if (!cancelled) {
                    console.error("Error loading budget:", loadError);
                    setError("Could not load your budget.");
                }
            } finally {
                if (!cancelled) {
                    setIsLoading(false);
                }
            }
        }

        void load();
        return () => {
            cancelled = true;
        };
    }, [loadBudgetData]);

    async function refreshBudget() {
        await loadBudgetData();
    }

    async function handleSaveBudget() {
        const budgetAmount = Number(amount);
        if (!amount.trim() || !Number.isFinite(budgetAmount) || budgetAmount <= 0) {
            setError("Please enter a valid budget amount.");
            return;
        }

        try {
            setError("");
            setNotice("");
            setIsSaving(true);
            await saveBudget(budgetAmount, token);
            await refreshBudget();
            setNotice("Your monthly budget has been saved.");
        } catch (saveError) {
            console.error("Error saving budget:", saveError);
            setError("Could not save your budget.");
        } finally {
            setIsSaving(false);
        }
    }

    async function handleAddFixedExpense() {
        const expenseAmount = Number(fixedExpenseAmount);
        if (
            !fixedExpenseAmount.trim() ||
            !Number.isFinite(expenseAmount) ||
            expenseAmount <= 0
        ) {
            setError("Please enter a valid fixed expense amount.");
            return;
        }

        try {
            setError("");
            setNotice("");
            setIsAddingExpense(true);
            await addFixedExpense(
                expenseAmount,
                fixedExpenseCategory,
                token,
            );
            setFixedExpenseAmount("");
            setFixedExpenseCategory(FIXED_EXPENSE_CATEGORIES[0]);
            await refreshBudget();
            setNotice("Fixed expense added.");
        } catch (saveError) {
            console.error("Error adding fixed expense:", saveError);
            setError("Could not add the fixed expense.");
        } finally {
            setIsAddingExpense(false);
        }
    }

    async function handleDeleteFixedExpense(expenseId: number) {
        try {
            setError("");
            setNotice("");
            await deleteFixedExpense(expenseId, token);
            await refreshBudget();
            setNotice("Fixed expense deleted.");
        } catch (deleteError) {
            console.error("Error deleting fixed expense:", deleteError);
            setError("Could not delete the fixed expense.");
        }
    }

    function beginSubBudgetEditing() {
        const drafts: Record<number, SubBudgetDraft> = {};
        subBudgets.forEach((item) => {
            drafts[item.id] = {
                name: item.name,
                amount: String(item.amount),
                color: item.color || DEFAULT_COLOR,
            };
        });
        setSubBudgetDrafts(drafts);
        setIsEditingSubBudgets(true);
        setOpenColorPicker(null);
        setError("");
        setNotice("");
    }

    function cancelSubBudgetEditing() {
        setIsEditingSubBudgets(false);
        setSubBudgetDrafts({});
        setOpenColorPicker(null);
    }

    function updateSubBudgetDraft(
        id: number,
        field: keyof SubBudgetDraft,
        value: string,
    ) {
        setSubBudgetDrafts((current) => ({
            ...current,
            [id]: {
                ...current[id],
                [field]: value,
            },
        }));
    }

    async function handleSaveSubBudgetEdits() {
        for (const item of subBudgets) {
            const draft = subBudgetDrafts[item.id];
            const parsedAmount = Number(draft?.amount);

            if (
                !draft?.name.trim() ||
                !draft.amount.trim() ||
                !Number.isFinite(parsedAmount) ||
                parsedAmount <= 0
            ) {
                setError(`Enter a valid name and amount for "${item.name}".`);
                return;
            }
        }

        try {
            setError("");
            setNotice("");
            setIsSavingSubBudgetEdits(true);

            // Save sequentially so a failed request does not hide which item failed.
            for (const item of subBudgets) {
                const draft = subBudgetDrafts[item.id];
                await updateSubBudget(
                    item.id,
                    draft.name.trim(),
                    Number(draft.amount),
                    token,
                    draft.color,
                );
            }

            await refreshBudget();
            setIsEditingSubBudgets(false);
            setSubBudgetDrafts({});
            setNotice("Sub-budgets updated.");
        } catch (saveError) {
            console.error("Error updating sub-budgets:", saveError);
            setError(
                "Could not save all sub-budgets. Any changes already saved remain in place; please review and try again.",
            );
            await refreshBudget();
        } finally {
            setIsSavingSubBudgetEdits(false);
        }
    }

    async function handleCreateSubBudget(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();
        const parsedAmount = Number(subBudgetAmount);

        if (
            !subBudgetName.trim() ||
            !subBudgetAmount.trim() ||
            !Number.isFinite(parsedAmount) ||
            parsedAmount <= 0
        ) {
            setError("Enter a sub-budget name and a valid amount greater than zero.");
            return;
        }

        try {
            setError("");
            setNotice("");
            setIsSavingSubBudget(true);
            await createSubBudget(
                subBudgetName.trim(),
                parsedAmount,
                token,
                newSubBudgetColor,
            );
            setSubBudgetName("");
            setSubBudgetAmount("");
            setNewSubBudgetColor(DEFAULT_COLOR);
            setOpenColorPicker(null);
            await refreshBudget();
            setNotice("Sub-budget created.");
        } catch (saveError) {
            console.error("Error creating sub-budget:", saveError);
            setError("Could not create the sub-budget.");
        } finally {
            setIsSavingSubBudget(false);
        }
    }

    async function handleDeleteSubBudget(subBudget: SubBudget) {
        const linkedMappings = merchantMappings.filter(
            (mapping) => mapping.subBudgetId === subBudget.id,
        );

        if (linkedMappings.length > 0) {
            setError(
                `Cannot delete "${subBudget.name}" yet. Remove its ${linkedMappings.length} saved store mapping${linkedMappings.length === 1 ? "" : "s"} first.`,
            );
            return;
        }

        if (!window.confirm(`Delete the "${subBudget.name}" sub-budget?`)) {
            return;
        }

        try {
            setError("");
            setNotice("");
            await deleteSubBudget(subBudget.id, token);
            await refreshBudget();
            setNotice("Sub-budget deleted.");
        } catch (deleteError) {
            console.error("Error deleting sub-budget:", deleteError);
            setError(
                "Could not delete the sub-budget. Check whether any receipts or store mappings still refer to it.",
            );
        }
    }

    async function handleSaveMapping(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();
        const parsedSubBudgetId = Number(selectedSubBudgetId);

        if (
            !selectedStore.trim() ||
            !selectedSubBudgetId ||
            !Number.isFinite(parsedSubBudgetId)
        ) {
            setError("Enter a store name and choose a sub-budget.");
            return;
        }

        try {
            setError("");
            setNotice("");
            setIsSavingMapping(true);
            await saveMerchantMapping(
                selectedStore.trim(),
                parsedSubBudgetId,
                token,
            );
            setSelectedStore("");
            setSelectedSubBudgetId("");
            await refreshBudget();
            setNotice("Store mapping saved. Future receipts from this store will use this sub-budget.");
        } catch (saveError) {
            console.error("Error saving store mapping:", saveError);
            setError("Could not save the store mapping.");
        } finally {
            setIsSavingMapping(false);
        }
    }

    async function handleDeleteMapping(storeName: string) {
        try {
            setError("");
            setNotice("");
            await deleteMerchantMapping(storeName, token);
            await refreshBudget();
            setNotice(`The saved mapping for ${storeName} was deleted.`);
        } catch (deleteError) {
            console.error("Error deleting store mapping:", deleteError);
            setError("Could not delete the store mapping.");
        }
    }

    const totalFixedExpenses = useMemo(
        () => fixedExpenses.reduce((total, expense) => total + expense.amount, 0),
        [fixedExpenses],
    );

    const totalSubBudgetAmount = useMemo(
        () => subBudgets.reduce((total, item) => total + item.amount, 0),
        [subBudgets],
    );

    const totalAllocated = totalFixedExpenses + totalSubBudgetAmount;
    const unassignedAmount =
        savedAmount === null ? 0 : savedAmount - totalAllocated;
    const allocationScale =
        savedAmount !== null && savedAmount > 0
            ? Math.max(savedAmount, totalAllocated)
            : Math.max(totalAllocated, 1);

    function formatMoney(value: number) {
        return `${formatAmount(value)} kr`;
    }

    function getUsage(item: SubBudget) {
        return subBudgetUsage[String(item.id)] ?? 0;
    }


    function getDaysLeftText() {
        const days = getDaysRemainingInMonth();
        return `${days} day${days === 1 ? "" : "s"} left · resets ${
            new Date(new Date().getFullYear(), new Date().getMonth() + 1, 1)
                .toLocaleDateString("en-GB", { day: "numeric", month: "long" })
        }`;
    }

    if (isLoading) {
        return (
            <main className="mx-auto min-h-full max-w-6xl rounded-3xl bg-white px-5 py-8 shadow-sm sm:px-8">
                <p className="text-sm text-slate-500">Loading budget...</p>
            </main>
        );
    }

    return (
        <main className="mx-auto min-h-full max-w-6xl rounded-3xl bg-white px-5 py-7 shadow-sm sm:px-8 sm:py-9">
            <header className="mb-7 flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
                <div>
                    <p className="mb-2 text-xs font-semibold uppercase tracking-[0.16em] text-indigo-600">
                        Monthly overview
                    </p>
                    <h1 className="text-3xl font-bold tracking-tight text-slate-900">
                        Monthly Budget
                    </h1>
                    <p className="mt-1 text-sm text-slate-500">
                        Set a total, then give every part of it a job.
                    </p>
                    {savedAmount !== null && (
                        <p className="mt-2 text-xs text-slate-400">
                            {getDaysLeftText()}
                        </p>
                    )}
                </div>

                {budgetHistory.length > 0 && (
                    <div className="w-full rounded-xl border border-slate-200 bg-slate-50 p-3 sm:w-auto sm:min-w-48">
                        <label
                            htmlFor="budget-history"
                            className="mb-1 block text-xs font-medium text-slate-500"
                        >
                            Budget history
                        </label>
                        <select
                            id="budget-history"
                            value={selectedHistory?.id ?? ""}
                            onChange={(event) => {
                                const history = budgetHistory.find(
                                    (item) => item.id === Number(event.target.value),
                                );
                                setSelectedHistory(history ?? null);
                            }}
                            className="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-slate-800 outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-100"
                        >
                            <option value="">Current month</option>
                            {budgetHistory.map((history) => (
                                <option key={history.id} value={history.id}>
                                    {formatHistoryMonth(history)}
                                </option>
                            ))}
                        </select>
                    </div>
                )}
            </header>

            {selectedHistory && (
                <section className="mb-7 rounded-2xl border border-indigo-100 bg-indigo-50/60 p-5">
                    <div className="mb-4 flex items-center justify-between gap-3">
                        <div>
                            <p className="text-xs font-semibold uppercase tracking-wide text-indigo-600">
                                Historical snapshot
                            </p>
                            <h2 className="mt-1 text-lg font-semibold text-slate-900">
                                {formatHistoryMonth(selectedHistory)}
                            </h2>
                        </div>
                        <button
                            type="button"
                            onClick={() => setSelectedHistory(null)}
                            className="rounded-lg border border-indigo-200 bg-white px-3 py-2 text-sm font-medium text-indigo-700 hover:bg-indigo-50"
                        >
                            Back to current
                        </button>
                    </div>
                    <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
                        {[
                            ["Budget", selectedHistory.budgetAmount],
                            ["Spent", selectedHistory.spent],
                            ["Fixed expenses", selectedHistory.fixedExpenses],
                            ["Total used", selectedHistory.totalUsed],
                            ["Remaining", selectedHistory.remaining],
                        ].map(([label, value]) => (
                            <div key={String(label)} className="rounded-xl bg-white p-4">
                                <p className="text-xs font-medium text-slate-500">{label}</p>
                                <p className={`mt-1 text-lg font-bold ${
                                    label === "Remaining" && Number(value) < 0
                                        ? "text-red-600"
                                        : "text-slate-900"
                                }`}>
                                    {formatMoney(Number(value))}
                                </p>
                            </div>
                        ))}
                    </div>
                </section>
            )}

            <section className="mb-7 grid gap-4 lg:grid-cols-[minmax(0,1fr)_minmax(0,1.35fr)]">
                <div className="rounded-2xl bg-slate-50 p-5 sm:p-6">
                    <label
                        htmlFor="monthly-budget"
                        className="mb-2 block text-sm font-semibold text-slate-700"
                    >
                        Total monthly budget
                    </label>
                    <div className="flex gap-2">
                        <input
                            id="monthly-budget"
                            type="number"
                            min="0"
                            step="0.01"
                            value={amount}
                            onChange={(event) => setAmount(event.target.value)}
                            placeholder="20000"
                            className="min-w-0 flex-1 rounded-xl border border-slate-200 bg-white px-4 py-3 text-lg font-semibold text-slate-900 outline-none transition focus:border-indigo-500 focus:ring-4 focus:ring-indigo-100"
                        />
                        <span className="flex items-center text-sm text-slate-500">kr</span>
                        <button
                            type="button"
                            onClick={handleSaveBudget}
                            disabled={isSaving}
                            className="rounded-xl bg-indigo-600 px-5 py-3 text-sm font-semibold text-white shadow-sm transition hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                            {isSaving ? "Saving..." : "Save"}
                        </button>
                    </div>
                    <p className="mt-2 text-xs text-slate-500">
                        Include fixed expenses and all your sub-budgets.
                    </p>
                </div>

                {savedAmount !== null ? (
                    <div className="grid grid-cols-2 gap-3 sm:grid-cols-3">
                        <SummaryTile label="Fixed expenses" value={formatMoney(totalFixedExpenses)} />
                        <SummaryTile label="In sub-budgets" value={formatMoney(totalSubBudgetAmount)} />
                        <SummaryTile
                            label="Unassigned"
                            value={formatMoney(unassignedAmount)}
                            negative={unassignedAmount < 0}
                        />
                        <SummaryTile label="Spent this month" value={formatMoney(spent ?? 0)} />
                        <SummaryTile
                            label="Remaining"
                            value={formatMoney(remaining ?? 0)}
                            negative={(remaining ?? 0) < 0}
                        />
                        <SummaryTile
                            label="Budget used"
                            value={`${(percentageUsed ?? 0).toFixed(1)}%`}
                            negative={(percentageUsed ?? 0) > 100}
                        />
                    </div>
                ) : (
                    <div className="flex items-center rounded-2xl border border-dashed border-slate-300 p-5 text-sm text-slate-500">
                        Save your monthly budget to see the full budget overview.
                    </div>
                )}
            </section>

            {savedAmount !== null && (
                <section className="mb-8 rounded-2xl border border-slate-200 p-5 sm:p-6">
                    <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
                        <div>
                            <h2 className="text-lg font-semibold text-slate-900">
                                How your budget is split
                            </h2>
                            <p className="mt-1 text-xs text-slate-500">
                                Fixed expenses are reserved first, followed by your sub-budgets.
                            </p>
                        </div>
                        <span className={`rounded-full px-3 py-1.5 text-xs font-semibold ${
                            unassignedAmount < 0
                                ? "bg-red-50 text-red-700"
                                : "bg-indigo-50 text-indigo-700"
                        }`}>
                            {unassignedAmount < 0
                                ? `${formatMoney(Math.abs(unassignedAmount))} over-allocated`
                                : `${formatMoney(unassignedAmount)} not assigned yet`}
                        </span>
                    </div>

                    <div
                        className="flex h-5 w-full overflow-hidden rounded-full bg-slate-100"
                        role="img"
                        aria-label="Budget allocation chart"
                    >
                        {totalFixedExpenses > 0 && (
                            <div
                                title={`Fixed expenses: ${formatMoney(totalFixedExpenses)}`}
                                className="h-full shrink-0 bg-slate-400"
                                style={{ width: `${(totalFixedExpenses / allocationScale) * 100}%` }}
                            />
                        )}
                        {subBudgets.map((item) => (
                            <div
                                key={item.id}
                                title={`${item.name}: ${formatMoney(item.amount)}`}
                                className="h-full shrink-0"
                                style={{
                                    width: `${(item.amount / allocationScale) * 100}%`,
                                    backgroundColor: item.color || DEFAULT_COLOR,
                                }}
                            />
                        ))}
                        {unassignedAmount > 0 && (
                            <div
                                title={`Unassigned: ${formatMoney(unassignedAmount)}`}
                                className="h-full min-w-0 flex-1 bg-slate-100"
                            />
                        )}
                    </div>

                    <div className="mt-4 flex flex-wrap gap-x-5 gap-y-2">
                        <LegendItem color="#94A3B8" label={`Fixed expenses · ${formatMoney(totalFixedExpenses)}`} />
                        {subBudgets.map((item) => (
                            <LegendItem
                                key={item.id}
                                color={item.color || DEFAULT_COLOR}
                                label={`${item.name} · ${formatMoney(item.amount)}`}
                            />
                        ))}
                        {unassignedAmount > 0 && (
                            <LegendItem color="#E2E8F0" label={`Unassigned · ${formatMoney(unassignedAmount)}`} />
                        )}
                    </div>
                    {unassignedAmount < 0 && (
                        <p className="mt-3 text-xs font-medium text-red-600">
                            Your fixed expenses and sub-budget limits exceed the monthly budget.
                        </p>
                    )}
                </section>
            )}

            <section className="mb-8">
                <div className="mb-4 flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
                    <div>
                        <h2 className="text-xl font-semibold text-slate-900">Sub-budgets</h2>
                        <p className="mt-1 text-sm text-slate-500">
                            Spending from receipts is counted against the matching category.
                        </p>
                    </div>
                    <div className="flex flex-wrap gap-2">
                        {isEditingSubBudgets ? (
                            <>
                                <button
                                    type="button"
                                    onClick={cancelSubBudgetEditing}
                                    disabled={isSavingSubBudgetEdits}
                                    className="rounded-xl border border-slate-200 px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-50"
                                >
                                    Cancel
                                </button>
                                <button
                                    type="button"
                                    onClick={handleSaveSubBudgetEdits}
                                    disabled={isSavingSubBudgetEdits}
                                    className="rounded-xl bg-indigo-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-50"
                                >
                                    {isSavingSubBudgetEdits ? "Saving..." : "Save changes"}
                                </button>
                            </>
                        ) : (
                            <button
                                type="button"
                                onClick={beginSubBudgetEditing}
                                disabled={subBudgets.length === 0}
                                className="rounded-xl border border-slate-200 px-4 py-2.5 text-sm font-semibold text-slate-700 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-50"
                            >
                                Edit sub-budgets
                            </button>
                        )}
                    </div>
                </div>

                {subBudgets.length === 0 ? (
                    <div className="rounded-2xl border border-dashed border-slate-300 px-5 py-10 text-center">
                        <div className="mx-auto mb-3 flex h-11 w-11 items-center justify-center rounded-full bg-indigo-50 text-xl text-indigo-600">
                            +
                        </div>
                        <h3 className="font-semibold text-slate-900">No sub-budgets yet</h3>
                        <p className="mt-1 text-sm text-slate-500">
                            Create your first category below to start assigning your budget.
                        </p>
                    </div>
                ) : (
                    <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
                        {subBudgets.map((item) => {
                            const used = getUsage(item);
                            const isOverBudget = used > item.amount;
                            const left = item.amount - used;
                            const scale = Math.max(item.amount, used, 1);
                            const fillPercent = Math.min((used / scale) * 100, 100);
                            const limitPosition = Math.min((item.amount / scale) * 100, 100);
                            const draft = subBudgetDrafts[item.id];
                            const displayColor = isEditingSubBudgets
                                ? draft?.color || item.color || DEFAULT_COLOR
                                : item.color || DEFAULT_COLOR;
                            const pickerId = `edit-${item.id}`;

                            return (
                                <article
                                    key={item.id}
                                    className={`relative rounded-2xl border p-5 transition ${
                                        isOverBudget
                                            ? "border-red-200 bg-red-50/30"
                                            : "border-slate-200 bg-white hover:border-slate-300"
                                    }`}
                                >
                                    <div className="mb-4 flex items-start justify-between gap-3">
                                        <div className="flex min-w-0 items-center gap-2.5">
                                            <span
                                                className="h-3.5 w-3.5 shrink-0 rounded-full"
                                                style={{ backgroundColor: displayColor }}
                                            />
                                            {isEditingSubBudgets ? (
                                                <input
                                                    aria-label={`${item.name} name`}
                                                    value={draft?.name ?? item.name}
                                                    onChange={(event) =>
                                                        updateSubBudgetDraft(item.id, "name", event.target.value)
                                                    }
                                                    className="min-w-0 w-full rounded-lg border border-slate-200 px-2.5 py-1.5 text-sm font-semibold text-slate-900 outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-100"
                                                />
                                            ) : (
                                                <h3 className="truncate font-semibold text-slate-900">
                                                    {item.name}
                                                </h3>
                                            )}
                                        </div>
                                        <div className="shrink-0 text-right">
                                            <p className="text-[11px] font-medium uppercase tracking-wide text-slate-400">
                                                Limit
                                            </p>
                                            {isEditingSubBudgets ? (
                                                <div className="mt-1 flex items-center gap-1">
                                                    <input
                                                        aria-label={`${item.name} amount`}
                                                        type="number"
                                                        min="0.01"
                                                        step="0.01"
                                                        value={draft?.amount ?? String(item.amount)}
                                                        onChange={(event) =>
                                                            updateSubBudgetDraft(item.id, "amount", event.target.value)
                                                        }
                                                        className="w-24 rounded-lg border border-slate-200 px-2 py-1.5 text-right text-sm font-semibold text-slate-900 outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-100"
                                                    />
                                                    <span className="text-xs text-slate-500">kr</span>
                                                </div>
                                            ) : (
                                                <p className="mt-0.5 text-sm font-semibold text-slate-700">
                                                    {formatMoney(item.amount)}
                                                </p>
                                            )}
                                        </div>
                                    </div>

                                    {isEditingSubBudgets && (
                                        <div className="mb-4">
                                            <button
                                                type="button"
                                                onClick={() =>
                                                    setOpenColorPicker(openColorPicker === pickerId ? null : pickerId)
                                                }
                                                className="inline-flex items-center gap-2 rounded-lg border border-slate-200 px-3 py-2 text-xs font-medium text-slate-700 hover:bg-slate-50"
                                            >
                                                <span
                                                    className="h-4 w-4 rounded-full border border-black/10"
                                                    style={{ backgroundColor: displayColor }}
                                                />
                                                Change color
                                            </button>
                                            {openColorPicker === pickerId && (
                                                <div className="relative z-10 mt-2">
                                                    <ColorPalette
                                                        selectedColor={displayColor}
                                                        onSelect={(color) => {
                                                            updateSubBudgetDraft(item.id, "color", color);
                                                            setOpenColorPicker(null);
                                                        }}
                                                    />
                                                </div>
                                            )}
                                        </div>
                                    )}

                                    <div className="mb-4 min-h-[76px] text-center">
                                        <p className={`text-2xl font-bold tracking-tight ${
                                            isOverBudget ? "text-red-600" : "text-slate-900"
                                        }`}>
                                            {isOverBudget
                                                ? `${formatMoney(Math.abs(left))} over`
                                                : `${formatMoney(left)} left`}
                                        </p>
                                        <p className="mt-1 text-xs text-slate-500">
                                            {formatMoney(used)} spent this month
                                        </p>
                                    </div>

                                    <div className="relative pt-1">
                                        <div className="h-3 overflow-hidden rounded-full bg-slate-100">
                                            <div
                                                className="h-full rounded-full transition-all"
                                                style={{
                                                    width: `${fillPercent}%`,
                                                    backgroundColor: isOverBudget ? "#DC2626" : displayColor,
                                                }}
                                            />
                                        </div>
                                        <span
                                            aria-label="Budget limit"
                                            title={`Budget limit: ${formatMoney(item.amount)}`}
                                            className="absolute top-0 h-5 w-0.5 -translate-x-1/2 rounded-full bg-slate-900"
                                            style={{ left: `${limitPosition}%` }}
                                        />
                                    </div>

                                    <div className="mt-3 flex items-center justify-between gap-2 text-xs">
                                        <span className={isOverBudget ? "font-semibold text-red-600" : "text-slate-500"}>
                                            {item.amount > 0
                                                ? `${((used / item.amount) * 100).toFixed(0)}% used`
                                                : "0% used"}
                                        </span>
                                        <span className={`font-semibold ${
                                            isOverBudget ? "text-red-600" : "text-emerald-700"
                                        }`}>
                                            {isOverBudget ? "Over budget" : "On track"}
                                        </span>
                                    </div>

                                    {!isEditingSubBudgets && (
                                        <div className="mt-4 flex justify-end border-t border-slate-100 pt-3">
                                            <button
                                                type="button"
                                                onClick={() => void handleDeleteSubBudget(item)}
                                                className="rounded-lg px-2.5 py-1.5 text-xs font-semibold text-red-600 hover:bg-red-50"
                                            >
                                                Delete
                                            </button>
                                        </div>
                                    )}
                                </article>
                            );
                        })}
                    </div>
                )}

                {savedAmount !== null && (
                    <p className="mt-4 text-xs text-slate-500">
                        Total assigned to sub-budgets:{" "}
                        <span className="font-semibold text-slate-700">
                            {formatMoney(totalSubBudgetAmount)}
                        </span>
                        {" · "}Unassigned after fixed expenses:{" "}
                        <span className={`font-semibold ${
                            unassignedAmount < 0 ? "text-red-600" : "text-slate-700"
                        }`}>
                            {formatMoney(unassignedAmount)}
                        </span>
                    </p>
                )}
            </section>

            <section className="mb-8 rounded-2xl border border-slate-200 bg-slate-50/70 p-5 sm:p-6">
                <div className="mb-5">
                    <h2 className="text-lg font-semibold text-slate-900">Add sub-budget</h2>
                    <p className="mt-1 text-sm text-slate-500">
                        Give a category a name, monthly limit and its own color.
                    </p>
                </div>
                <form
                    onSubmit={handleCreateSubBudget}
                    className="grid gap-3 md:grid-cols-[minmax(0,1fr)_170px_auto_auto]"
                >
                    <input
                        aria-label="Sub-budget name"
                        maxLength={100}
                        value={subBudgetName}
                        onChange={(event) => setSubBudgetName(event.target.value)}
                        placeholder="e.g. Groceries"
                        className="min-w-0 rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm outline-none focus:border-indigo-500 focus:ring-4 focus:ring-indigo-100"
                    />
                    <div className="flex rounded-xl border border-slate-200 bg-white px-3 focus-within:border-indigo-500 focus-within:ring-4 focus-within:ring-indigo-100">
                        <input
                            aria-label="Sub-budget amount"
                            type="number"
                            min="0.01"
                            step="0.01"
                            value={subBudgetAmount}
                            onChange={(event) => setSubBudgetAmount(event.target.value)}
                            placeholder="Amount"
                            className="min-w-0 flex-1 bg-transparent py-3 text-sm outline-none"
                        />
                        <span className="flex items-center text-xs text-slate-400">kr</span>
                    </div>
                    <div className="relative">
                        <button
                            type="button"
                            onClick={() =>
                                setOpenColorPicker(openColorPicker === "create" ? null : "create")
                            }
                            className="flex h-full min-h-11 w-full items-center justify-center gap-2 rounded-xl border border-slate-200 bg-white px-4 text-sm font-medium text-slate-700 hover:bg-slate-50"
                        >
                            <span
                                className="h-4 w-4 rounded-full border border-black/10"
                                style={{ backgroundColor: newSubBudgetColor }}
                            />
                            Color
                        </button>
                        {openColorPicker === "create" && (
                            <div className="absolute right-0 top-full z-20 mt-2">
                                <ColorPalette
                                    selectedColor={newSubBudgetColor}
                                    onSelect={(color) => {
                                        setNewSubBudgetColor(color);
                                        setOpenColorPicker(null);
                                    }}
                                />
                            </div>
                        )}
                    </div>
                    <button
                        type="submit"
                        disabled={isSavingSubBudget}
                        className="rounded-xl bg-indigo-600 px-5 py-3 text-sm font-semibold text-white shadow-sm transition hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        {isSavingSubBudget ? "Adding..." : "+ Add"}
                    </button>
                </form>
            </section>

            <section className="mb-8">
                <div className="mb-4">
                    <h2 className="text-xl font-semibold text-slate-900">Fixed expenses</h2>
                    <p className="mt-1 text-sm text-slate-500">
                        Monthly bills are reserved before the rest is split into sub-budgets.
                    </p>
                </div>
                <div className="grid gap-5 lg:grid-cols-[minmax(0,0.9fr)_minmax(0,1.1fr)]">
                    <div className="rounded-2xl bg-slate-50 p-5">
                        <h3 className="font-semibold text-slate-900">Add fixed expense</h3>
                        <p className="mt-1 text-xs text-slate-500">
                            Add a recurring monthly expense to your budget.
                        </p>
                        <form
                            className="mt-4 space-y-3"
                            onSubmit={(event) => {
                                event.preventDefault();
                                void handleAddFixedExpense();
                            }}
                        >
                            <div>
                                <label
                                    htmlFor="fixed-expense-amount"
                                    className="mb-1.5 block text-xs font-semibold text-slate-600"
                                >
                                    Amount
                                </label>
                                <div className="flex rounded-xl border border-slate-200 bg-white px-3 focus-within:border-indigo-500 focus-within:ring-4 focus-within:ring-indigo-100">
                                    <input
                                        id="fixed-expense-amount"
                                        type="number"
                                        min="0.01"
                                        step="0.01"
                                        value={fixedExpenseAmount}
                                        onChange={(event) => setFixedExpenseAmount(event.target.value)}
                                        placeholder="799"
                                        className="min-w-0 flex-1 bg-transparent py-3 text-sm outline-none"
                                    />
                                    <span className="flex items-center text-xs text-slate-400">kr</span>
                                </div>
                            </div>
                            <div>
                                <label
                                    htmlFor="fixed-expense-category"
                                    className="mb-1.5 block text-xs font-semibold text-slate-600"
                                >
                                    Category
                                </label>
                                <select
                                    id="fixed-expense-category"
                                    value={fixedExpenseCategory}
                                    onChange={(event) => setFixedExpenseCategory(event.target.value)}
                                    className="w-full rounded-xl border border-slate-200 bg-white px-3 py-3 text-sm outline-none focus:border-indigo-500 focus:ring-4 focus:ring-indigo-100"
                                >
                                    {FIXED_EXPENSE_CATEGORIES.map((category) => (
                                        <option key={category} value={category}>{category}</option>
                                    ))}
                                </select>
                            </div>
                            <button
                                type="submit"
                                disabled={isAddingExpense}
                                className="w-full rounded-xl bg-indigo-600 px-4 py-3 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-50"
                            >
                                {isAddingExpense ? "Adding..." : "Add fixed expense"}
                            </button>
                        </form>
                    </div>

                    <div className="rounded-2xl border border-slate-200 p-5">
                        <div className="flex items-center justify-between gap-3">
                            <div>
                                <h3 className="font-semibold text-slate-900">Your fixed expenses</h3>
                                <p className="mt-1 text-xs text-slate-500">
                                    {formatMoney(totalFixedExpenses)} reserved each month
                                </p>
                            </div>
                            <span className="rounded-full bg-slate-100 px-3 py-1 text-xs font-semibold text-slate-600">
                                {fixedExpenses.length} items
                            </span>
                        </div>
                        <div className="mt-4 space-y-2">
                            {fixedExpenses.length === 0 ? (
                                <p className="rounded-xl bg-slate-50 px-4 py-5 text-sm text-slate-500">
                                    No fixed expenses added yet.
                                </p>
                            ) : (
                                fixedExpenses.map((expense) => (
                                    <div
                                        key={expense.id}
                                        className="flex items-center justify-between gap-3 rounded-xl border border-slate-100 px-4 py-3"
                                    >
                                        <div className="flex min-w-0 items-center gap-3">
                                            <span
                                                className="h-3 w-3 shrink-0 rounded-full"
                                                style={{
                                                    backgroundColor: CATEGORY_COLORS[getCategoryLabel(expense.category)] ?? "#94A3B8",
                                                }}
                                            />
                                            <div className="min-w-0">
                                                <p className="truncate text-sm font-semibold text-slate-800">
                                                    {expense.category}
                                                </p>
                                                <p className="text-xs text-slate-500">Monthly expense</p>
                                            </div>
                                        </div>
                                        <div className="flex shrink-0 items-center gap-3">
                                            <span className="text-sm font-semibold text-slate-800">
                                                {formatMoney(expense.amount)}
                                            </span>
                                            <button
                                                type="button"
                                                onClick={() => void handleDeleteFixedExpense(expense.id)}
                                                className="text-xs font-semibold text-red-600 hover:text-red-700"
                                            >
                                                Delete
                                            </button>
                                        </div>
                                    </div>
                                ))
                            )}
                        </div>
                    </div>
                </div>
            </section>

            <section className="grid gap-5 lg:grid-cols-2">
                <div className="rounded-2xl border border-slate-200 p-5 sm:p-6">
                    <h2 className="text-lg font-semibold text-slate-900">Store-to-category mapping</h2>
                    <p className="mt-1 text-sm text-slate-500">
                        Choose which sub-budget purchases from a store should be associated with.
                    </p>
                    <form className="mt-5 space-y-3" onSubmit={handleSaveMapping}>
                        <div>
                            <label
                                htmlFor="mapping-store"
                                className="mb-1.5 block text-xs font-semibold text-slate-600"
                            >
                                Store name
                            </label>
                            <input
                                id="mapping-store"
                                value={selectedStore}
                                onChange={(event) => setSelectedStore(event.target.value)}
                                placeholder="e.g. KIWI"
                                className="w-full rounded-xl border border-slate-200 px-4 py-3 text-sm outline-none focus:border-indigo-500 focus:ring-4 focus:ring-indigo-100"
                            />
                        </div>
                        <div>
                            <label
                                htmlFor="mapping-sub-budget"
                                className="mb-1.5 block text-xs font-semibold text-slate-600"
                            >
                                Sub-budget
                            </label>
                            <select
                                id="mapping-sub-budget"
                                value={selectedSubBudgetId}
                                onChange={(event) => setSelectedSubBudgetId(event.target.value)}
                                className="w-full rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm outline-none focus:border-indigo-500 focus:ring-4 focus:ring-indigo-100"
                            >
                                <option value="">Choose category</option>
                                {subBudgets.map((item) => (
                                    <option key={item.id} value={item.id}>{item.name}</option>
                                ))}
                            </select>
                        </div>
                        <button
                            type="submit"
                            disabled={isSavingMapping || subBudgets.length === 0}
                            className="w-full rounded-xl bg-indigo-600 px-4 py-3 text-sm font-semibold text-white hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                            {isSavingMapping ? "Saving..." : "Save store mapping"}
                        </button>
                    </form>
                    <p className="mt-3 text-xs leading-5 text-slate-400">
                        A saved mapping is applied to future receipts from this store for your account.
                    </p>
                </div>

                <div className="rounded-2xl border border-slate-200 p-5 sm:p-6">
                    <h2 className="text-lg font-semibold text-slate-900">Saved store mappings</h2>
                    <p className="mt-1 text-sm text-slate-500">
                        These mappings are saved for your account.
                    </p>
                    <div className="mt-5 space-y-2">
                        {merchantMappings.length === 0 ? (
                            <p className="rounded-xl bg-slate-50 px-4 py-5 text-sm text-slate-500">
                                No store mappings saved yet.
                            </p>
                        ) : (
                            merchantMappings.map((mapping) => {
                                const linkedBudget = subBudgets.find(
                                    (item) => item.id === mapping.subBudgetId,
                                );
                                return (
                                    <div
                                        key={mapping.id}
                                        className="flex items-center justify-between gap-3 rounded-xl border border-slate-100 px-4 py-3"
                                    >
                                        <div className="flex min-w-0 items-center gap-3">
                                            <span
                                                className="h-3 w-3 shrink-0 rounded-full"
                                                style={{
                                                    backgroundColor: linkedBudget?.color ?? DEFAULT_COLOR,
                                                }}
                                            />
                                            <div className="min-w-0">
                                                <p className="truncate text-sm font-semibold text-slate-800">
                                                    {mapping.storeName}
                                                </p>
                                                <p className="truncate text-xs text-slate-500">
                                                    {linkedBudget?.name ?? "Sub-budget unavailable"}
                                                </p>
                                            </div>
                                        </div>
                                        <button
                                            type="button"
                                            onClick={() => void handleDeleteMapping(mapping.storeName)}
                                            className="shrink-0 text-xs font-semibold text-red-600 hover:text-red-700"
                                        >
                                            Delete
                                        </button>
                                    </div>
                                );
                            })
                        )}
                    </div>
                </div>
            </section>

            {(error || notice) && (
                <div
                    role={error ? "alert" : "status"}
                    className={`mt-6 rounded-xl px-4 py-3 text-sm ${
                        error
                            ? "border border-red-200 bg-red-50 text-red-700"
                            : "border border-emerald-200 bg-emerald-50 text-emerald-700"
                    }`}
                >
                    {error || notice}
                </div>
            )}
        </main>
    );
}

function SummaryTile({
                         label,
                         value,
                         negative = false,
                     }: {
    label: string;
    value: string;
    negative?: boolean;
}) {
    return (
        <div className="rounded-2xl border border-slate-200 bg-white p-4">
            <p className="text-xs font-medium text-slate-500">{label}</p>
            <p className={`mt-1.5 text-lg font-bold tracking-tight ${
                negative ? "text-red-600" : "text-slate-900"
            }`}>
                {value}
            </p>
        </div>
    );
}

function LegendItem({ color, label }: { color: string; label: string }) {
    return (
        <div className="flex items-center gap-2 text-xs text-slate-600">
            <span
                className="h-2.5 w-2.5 shrink-0 rounded-sm"
                style={{ backgroundColor: color }}
            />
            <span>{label}</span>
        </div>
    );
}
