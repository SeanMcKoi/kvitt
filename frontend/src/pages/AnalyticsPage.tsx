import { useEffect, useState } from "react";

import type { User } from "../types/auth";
import {
    getSpendingSummary,
    getSpendingByCategory,
    getSpendingByStore,
    getSpendingByMonth,
} from "../services/analyticsService";
import type {
    SpendingSummary,
    CategorySpent,
    StoreSpent,
    MonthlySpent,
} from "../services/analyticsService";

interface AnalyticsPageProps {
    user: User;
    token: string;
}

export default function AnalyticsPage({
                                          user,
                                          token,
                                      }: AnalyticsPageProps) {

    const [summary, setSummary] =
        useState<SpendingSummary | null>(null);

    const [categories, setCategories] =
        useState<CategorySpent[]>([]);

    const [stores, setStores] =
        useState<StoreSpent[]>([]);

    const [months, setMonths] =
        useState<MonthlySpent[]>([]);

    const [isLoading, setIsLoading] =
        useState(true);

    const [error, setError] =
        useState("");

    async function loadAnalytics() {
        try {
            const [
                summaryData,
                categoryData,
                storeData,
                monthData,
            ] = await Promise.all([
                getSpendingSummary(user.id, token),
                getSpendingByCategory(user.id, token),
                getSpendingByStore(user.id, token),
                getSpendingByMonth(user.id, token),
            ]);

            setSummary(summaryData);
            setCategories(categoryData);
            setStores(storeData);
            setMonths(monthData);

        } catch (error) {
            console.error(
                "Error loading analytics:",
                error
            );

            setError(
                "Could not load your analytics."
            );
        } finally {
            setIsLoading(false);
        }
    }

    useEffect(() => {
        loadAnalytics();
    }, [user.id, token]);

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

    function formatMonth(
        month: string
    ) {
        const [year, monthNumber] =
            month.split("-").map(Number);

        return new Date(year, monthNumber - 1)
            .toLocaleDateString(
                "no-NO",
                {
                    month: "short",
                    year: "numeric",
                }
            );
    }

    if (isLoading) {
        return (
            <main className="min-h-full rounded-3xl bg-white px-6 py-8 shadow-sm sm:px-8">
                <p className="text-gray-500">
                    Loading analytics...
                </p>
            </main>
        );
    }

    const totalSpent =
        summary?.totalSpent ?? 0;

    const receiptCount =
        summary?.receiptCount ?? 0;

    const averagePerReceipt =
        receiptCount > 0
            ? totalSpent / receiptCount
            : 0;

    const currentMonthKey =
        new Date().toISOString().slice(0, 7);

    const spentThisMonth =
        months.find(
            (month) => month.month === currentMonthKey
        )?.totalSpent ?? 0;

    const recentMonths =
        months.slice(-12);

    const maxMonthlySpend =
        Math.max(
            0,
            ...recentMonths.map(
                (month) => month.totalSpent
            )
        );

    const categoryTotal =
        categories.reduce(
            (sum, category) => sum + category.totalSpent,
            0
        );

    const hasData =
        receiptCount > 0;

    return (
        <main className="min-h-full rounded-3xl bg-white px-6 py-8 shadow-sm sm:px-8">

            <header className="mb-8">
                <h1 className="text-3xl font-bold tracking-tight text-gray-900">
                    Analytics
                </h1>

                <p className="mt-1 text-gray-500">
                    See where your money goes.
                </p>
            </header>

            {error && (
                <p className="mb-6 rounded-lg bg-red-50 px-4 py-3 text-sm text-red-600">
                    {error}
                </p>
            )}

            <section className="grid max-w-5xl gap-4 sm:grid-cols-2 lg:grid-cols-4">

                <div className="rounded-2xl border border-gray-200 p-6">
                    <p className="text-sm font-medium text-gray-500">
                        Total spent
                    </p>

                    <p className="mt-2 text-2xl font-bold text-gray-900">
                        {formatAmount(totalSpent)} kr
                    </p>
                </div>

                <div className="rounded-2xl border border-gray-200 p-6">
                    <p className="text-sm font-medium text-gray-500">
                        Spent this month
                    </p>

                    <p className="mt-2 text-2xl font-bold text-gray-900">
                        {formatAmount(spentThisMonth)} kr
                    </p>
                </div>

                <div className="rounded-2xl border border-gray-200 p-6">
                    <p className="text-sm font-medium text-gray-500">
                        Receipts
                    </p>

                    <p className="mt-2 text-2xl font-bold text-gray-900">
                        {receiptCount}
                    </p>
                </div>

                <div className="rounded-2xl border border-gray-200 p-6">
                    <p className="text-sm font-medium text-gray-500">
                        Average per receipt
                    </p>

                    <p className="mt-2 text-2xl font-bold text-gray-900">
                        {formatAmount(averagePerReceipt)} kr
                    </p>
                </div>

            </section>

            {!hasData && !error && (
                <section className="mt-8 max-w-5xl rounded-2xl bg-gray-50 p-6">
                    <p className="text-gray-500">
                        No receipts yet. Add receipts to see your spending analytics.
                    </p>
                </section>
            )}

            {hasData && (
                <>
                    <section className="mt-8 max-w-5xl rounded-2xl bg-gray-50 p-6">
                        <h2 className="text-lg font-semibold text-gray-900">
                            Spending by month
                        </h2>

                        <div className="mt-6 flex h-56 items-end gap-2 sm:gap-3">
                            {recentMonths.map((month) => {
                                const height =
                                    maxMonthlySpend > 0
                                        ? (month.totalSpent / maxMonthlySpend) * 100
                                        : 0;

                                return (
                                    <div
                                        key={month.month}
                                        className="flex h-full flex-1 flex-col items-center justify-end gap-2"
                                    >
                                        <div
                                            title={`${formatAmount(month.totalSpent)} kr`}
                                            className={`w-full max-w-12 rounded-t-md transition-all ${
                                                month.month === currentMonthKey
                                                    ? "bg-indigo-600"
                                                    : "bg-indigo-300 hover:bg-indigo-400"
                                            }`}
                                            style={{
                                                height: `${Math.max(height, 2)}%`,
                                            }}
                                        />

                                        <span className="text-xs whitespace-nowrap text-gray-500">
                                            {formatMonth(month.month)}
                                        </span>
                                    </div>
                                );
                            })}
                        </div>
                    </section>

                    <section className="mt-8 grid max-w-5xl gap-4 lg:grid-cols-2">

                        <div className="rounded-2xl border border-gray-200 p-6">
                            <h2 className="text-lg font-semibold text-gray-900">
                                Spending by category
                            </h2>

                            {categories.length === 0 ? (
                                <p className="mt-4 text-sm text-gray-500">
                                    No category data yet.
                                </p>
                            ) : (
                                <ul className="mt-4 space-y-4">
                                    {categories.map((category) => {
                                        const share =
                                            categoryTotal > 0
                                                ? (category.totalSpent / categoryTotal) * 100
                                                : 0;

                                        return (
                                            <li key={category.category}>
                                                <div className="flex items-baseline justify-between gap-4 text-sm">
                                                    <span className="font-medium text-gray-700">
                                                        {category.category}
                                                    </span>

                                                    <span className="text-gray-900">
                                                        {formatAmount(category.totalSpent)} kr
                                                    </span>
                                                </div>

                                                <div className="mt-1.5 h-2 rounded-full bg-gray-100">
                                                    <div
                                                        className="h-2 rounded-full bg-indigo-500"
                                                        style={{
                                                            width: `${share}%`,
                                                        }}
                                                    />
                                                </div>

                                                <p className="mt-1 text-xs text-gray-500">
                                                    {share.toFixed(1)} % · {category.itemCount} items
                                                </p>
                                            </li>
                                        );
                                    })}
                                </ul>
                            )}
                        </div>

                        <div className="rounded-2xl border border-gray-200 p-6">
                            <h2 className="text-lg font-semibold text-gray-900">
                                Top stores
                            </h2>

                            {stores.length === 0 ? (
                                <p className="mt-4 text-sm text-gray-500">
                                    No store data yet.
                                </p>
                            ) : (
                                <table className="mt-4 w-full text-sm">
                                    <thead>
                                        <tr className="border-b border-gray-200 text-left text-gray-500">
                                            <th className="pb-2 font-medium">
                                                Store
                                            </th>

                                            <th className="pb-2 text-right font-medium">
                                                Receipts
                                            </th>

                                            <th className="pb-2 text-right font-medium">
                                                Spent
                                            </th>
                                        </tr>
                                    </thead>

                                    <tbody>
                                        {stores.slice(0, 10).map((store) => (
                                            <tr
                                                key={store.storeName}
                                                className="border-b border-gray-100 last:border-0"
                                            >
                                                <td className="py-2.5 font-medium text-gray-700">
                                                    {store.storeName}
                                                </td>

                                                <td className="py-2.5 text-right text-gray-500">
                                                    {store.receiptCount}
                                                </td>

                                                <td className="py-2.5 text-right text-gray-900">
                                                    {formatAmount(store.totalSpent)} kr
                                                </td>
                                            </tr>
                                        ))}
                                    </tbody>
                                </table>
                            )}
                        </div>

                    </section>
                </>
            )}

        </main>
    );
}
