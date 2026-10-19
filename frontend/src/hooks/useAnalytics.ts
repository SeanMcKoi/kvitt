import { useEffect, useState } from "react";

import {
    getInsights,
    getSpendingByCategory,
    getSpendingByDay,
    getSpendingByMonth,
    getSpendingByMonthAndCategory,
    getSpendingByStore,
    getSpendingSummary,
    getTopItems,
} from "../services/analyticsService";
import type {
    AnalyticsFilter,
    CategorySpent,
    DailySpent,
    Insight,
    MonthlyCategorySpent,
    MonthlySpent,
    SpendingSummary,
    StoreSpent,
    TopItem,
} from "../services/analyticsService";

export interface AnalyticsQuery {
    filter: AnalyticsFilter;
    previous: AnalyticsFilter | null;
    chart: AnalyticsFilter;
}

export interface AnalyticsData {
    summary: SpendingSummary;
    previousSummary: SpendingSummary | null;
    categories: CategorySpent[];
    stores: StoreSpent[];
    months: MonthlySpent[];
    monthCategories: MonthlyCategorySpent[];
    days: DailySpent[];
    topItemsBySpend: TopItem[];
    topItemsByCount: TopItem[];
    insights: Insight[];
}

const TOP_ITEMS = 10;

interface LoadState {
    query: AnalyticsQuery;
    data: AnalyticsData | null;
    error: string;
}

export function useAnalytics(
    userId: number,
    token: string,
    query: AnalyticsQuery
) {
    const [state, setState] =
        useState<LoadState | null>(null);

    useEffect(() => {
        const controller = new AbortController();
        const { signal } = controller;
        const { filter, previous, chart } = query;

        Promise.all([
            getSpendingSummary(userId, token, filter, signal),
            previous
                ? getSpendingSummary(userId, token, previous, signal)
                : Promise.resolve(null),
            getSpendingByCategory(userId, token, { ...filter, category: null }, signal),
            getSpendingByStore(userId, token, { ...filter, store: null }, signal),
            getSpendingByMonth(userId, token, chart, signal),
            getSpendingByMonthAndCategory(userId, token, chart, signal),
            getSpendingByDay(userId, token, filter, signal),
            getTopItems(userId, token, filter, "spend", TOP_ITEMS, signal),
            getTopItems(userId, token, filter, "count", TOP_ITEMS, signal),
            getInsights(userId, token, filter, signal),
        ])
            .then(([
                summary,
                previousSummary,
                categories,
                stores,
                months,
                monthCategories,
                days,
                topItemsBySpend,
                topItemsByCount,
                insights,
            ]) => {
                setState({
                    query,
                    data: {
                        summary,
                        previousSummary,
                        categories,
                        stores,
                        months,
                        monthCategories,
                        days,
                        topItemsBySpend,
                        topItemsByCount,
                        insights,
                    },
                    error: "",
                });
            })
            .catch((error) => {
                if (signal.aborted) {
                    return;
                }

                console.error(
                    "Error loading analytics:",
                    error
                );

                setState((current) => ({
                    query,
                    data: current?.data ?? null,
                    error: "Could not load your analytics.",
                }));
            });

        return () => controller.abort();
    }, [userId, token, query]);

    return {
        data: state?.data ?? null,
        error: state?.error ?? "",
        isLoading: state === null,
        isRefreshing: state !== null && state.query !== query,
    };
}
