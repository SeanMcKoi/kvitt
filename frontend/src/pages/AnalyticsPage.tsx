import { useMemo } from "react";
import { useSearchParams } from "react-router-dom";

import type { User } from "../types/auth";
import { useAnalytics } from "../hooks/useAnalytics";
import type { AnalyticsQuery } from "../hooks/useAnalytics";
import { useMonthlyBudget } from "../hooks/useMonthlyBudget";
import { usePriceHistory } from "../hooks/usePriceHistory";
import { getSpendingByStore } from "../services/analyticsService";
import type { Insight } from "../services/analyticsService";

import ActiveFilters from "../components/analytics/ActiveFilters";
import AnalyticsSkeleton from "../components/analytics/AnalyticsSkeleton";
import CategoryBreakdown from "../components/analytics/CategoryBreakdown";
import ForecastCard from "../components/analytics/ForecastCard";
import InsightsFeed from "../components/analytics/InsightsFeed";
import KpiCards from "../components/analytics/KpiCards";
import MonthlyChart from "../components/analytics/MonthlyChart";
import PeriodPicker from "../components/analytics/PeriodPicker";
import PriceHistoryPanel from "../components/analytics/PriceHistoryPanel";
import SpendingHeatmap from "../components/analytics/SpendingHeatmap";
import StoreTable from "../components/analytics/StoreTable";
import TopItems from "../components/analytics/TopItems";

import { categoryColorMap } from "../utils/chartColors";
import { formatDateRange } from "../utils/format";
import {
    chartRange,
    DEFAULT_PERIOD,
    parsePreset,
    resolvePeriod,
    toIsoDate,
} from "../utils/period";
import type { PeriodPreset } from "../utils/period";

interface AnalyticsPageProps {
    user: User;
    token: string;
}

export default function AnalyticsPage({
                                          user,
                                          token,
                                      }: AnalyticsPageProps) {

    const [searchParams, setSearchParams] =
        useSearchParams();

    const preset =
        parsePreset(searchParams.get("period"));

    const customFrom =
        searchParams.get("from") ?? "";

    const customTo =
        searchParams.get("to") ?? "";

    const category =
        searchParams.get("category") || null;

    const store =
        searchParams.get("store") || null;

    const today =
        toIsoDate(new Date());

    const period = useMemo(
        () => resolvePeriod(preset, { from: customFrom, to: customTo }),
        [preset, customFrom, customTo]
    );

    const trendRange = useMemo(
        () => chartRange(period.range),
        [period]
    );

    const query = useMemo<AnalyticsQuery>(
        () => ({
            filter: { ...period.range, category, store },
            previous: period.previous ? { ...period.previous, category, store } : null,
            chart: { ...trendRange, category, store },
        }),
        [period, trendRange, category, store]
    );

    const {
        data,
        error,
        isLoading,
        isRefreshing,
    } = useAnalytics(user.id, token, query);

    const budgets =
        useMonthlyBudget(user.id, token);

    const priceHistory =
        usePriceHistory(user.id, token);

    const categoryColors = useMemo(
        () => categoryColorMap((data?.categories ?? []).map((entry) => entry.category)),
        [data?.categories]
    );

    function updateParams(
        changes: Record<string, string | null>,
        replace = false
    ) {
        setSearchParams(
            (current) => {
                const next = new URLSearchParams(current);

                for (const [key, value] of Object.entries(changes)) {
                    if (value) {
                        next.set(key, value);
                    } else {
                        next.delete(key);
                    }
                }

                return next;
            },
            { replace }
        );
    }

    function handlePresetChange(
        nextPreset: PeriodPreset
    ) {
        updateParams({
            period: nextPreset === DEFAULT_PERIOD ? null : nextPreset,
            from: nextPreset === "custom" ? period.range?.from ?? null : null,
            to: nextPreset === "custom" ? period.range?.to ?? null : null,
        });
    }

    function handleCustomChange(
        from: string,
        to: string
    ) {
        updateParams({ from, to }, true);
    }

    function showRange(
        from: string,
        to: string
    ) {
        updateParams({
            period: "custom",
            from,
            to: to > today ? today : to,
        });
    }

    function handleSelectMonth(
        month: string
    ) {
        const [year, monthNumber] = month.split("-").map(Number);
        const lastDay = toIsoDate(new Date(year, monthNumber, 0));

        showRange(`${month}-01`, lastDay);
    }

    function toggleParam(
        key: "category" | "store",
        value: string
    ) {
        updateParams({ [key]: searchParams.get(key) === value ? null : value });
    }

    function handleOpenInsight(
        insight: Insight
    ) {
        const { link } = insight;

        if (link.item) {
            priceHistory.open(link.item);
            return;
        }

        updateParams({
            category: link.category,
            store: link.store,
            ...(link.from && link.to
                ? { period: "custom", from: link.from, to: link.to }
                : {}),
        });
    }

    function loadDayStores(
        date: string
    ) {
        return getSpendingByStore(user.id, token, { from: date, to: date, category, store });
    }

    const hasData =
        (data?.summary.receiptCount ?? 0) > 0;

    const hasDrillDown =
        !!category || !!store;

    const currentMonth =
        today.slice(0, 7);

    const showForecast =
        !!data && period.range?.to === today && !hasDrillDown;

    return (
        <main className="min-h-full rounded-3xl bg-white px-6 py-8 shadow-sm sm:px-8">

            <header className="mb-6 flex max-w-5xl flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
                <div>
                    <h1 className="text-3xl font-bold tracking-tight text-gray-900">
                        Analytics
                    </h1>

                    <p className="mt-1 text-gray-500">
                        {period.range
                            ? `Where your money went, ${formatDateRange(period.range.from, period.range.to)}.`
                            : "See where your money goes."}
                    </p>
                </div>

                <PeriodPicker
                    preset={preset}
                    customFrom={customFrom}
                    customTo={customTo}
                    today={today}
                    onPresetChange={handlePresetChange}
                    onCustomChange={handleCustomChange}
                />
            </header>

            <ActiveFilters
                category={category}
                store={store}
                onClearCategory={() => updateParams({ category: null })}
                onClearStore={() => updateParams({ store: null })}
                onClearAll={() => updateParams({ category: null, store: null })}
            />

            {error && (
                <p className="mb-6 max-w-5xl rounded-lg bg-red-50 px-4 py-3 text-sm text-red-600">
                    {error}
                </p>
            )}

            {isLoading && (
                <AnalyticsSkeleton />
            )}

            {data && (
                <div
                    aria-busy={isRefreshing}
                    className={`transition-opacity duration-200 ${
                        isRefreshing ? "opacity-60" : "opacity-100"
                    }`}
                >
                    <InsightsFeed
                        insights={data.insights}
                        onOpen={handleOpenInsight}
                    />

                    <KpiCards
                        summary={data.summary}
                        previousSummary={data.previousSummary}
                        previousRange={period.previous}
                    />

                    {showForecast && (
                        <ForecastCard
                            spentSoFar={data.months.find((month) => month.month === currentMonth)?.totalSpent ?? 0}
                            budget={budgets.get(currentMonth) ?? null}
                            today={today}
                        />
                    )}

                    {!hasData && (
                        <section className="mt-8 max-w-5xl rounded-2xl bg-gray-50 p-6">
                            {hasDrillDown || period.range ? (
                                <div className="flex flex-wrap items-center justify-between gap-4">
                                    <p className="text-gray-500">
                                        {hasDrillDown
                                            ? "No receipts match these filters in this period."
                                            : "No receipts in this period."}
                                    </p>

                                    <button
                                        type="button"
                                        onClick={() => hasDrillDown
                                            ? updateParams({ category: null, store: null })
                                            : handlePresetChange("all")}
                                        className="rounded-lg bg-white px-3 py-1.5 text-sm font-medium text-indigo-700 shadow-sm hover:bg-indigo-50"
                                    >
                                        {hasDrillDown ? "Clear filters" : "Show all time"}
                                    </button>
                                </div>
                            ) : (
                                <p className="text-gray-500">
                                    No receipts yet. Add receipts to see your spending analytics.
                                </p>
                            )}
                        </section>
                    )}

                    {hasData && (
                        <>
                            <MonthlyChart
                                months={data.months}
                                monthCategories={data.monthCategories}
                                categoryColors={categoryColors}
                                budgets={hasDrillDown ? new Map() : budgets}
                                range={trendRange}
                                highlight={period.range}
                                currentMonth={currentMonth}
                                onSelectMonth={handleSelectMonth}
                            />

                            <section className="mt-8 grid max-w-5xl gap-4 lg:grid-cols-2">
                                <CategoryBreakdown
                                    categories={data.categories}
                                    categoryColors={categoryColors}
                                    selected={category}
                                    onSelect={(value) => toggleParam("category", value)}
                                />

                                <StoreTable
                                    stores={data.stores}
                                    selected={store}
                                    onSelect={(value) => toggleParam("store", value)}
                                />
                            </section>

                            <TopItems
                                bySpend={data.topItemsBySpend}
                                byCount={data.topItemsByCount}
                                onOpenItem={priceHistory.open}
                            />

                            <SpendingHeatmap
                                days={data.days}
                                range={period.range}
                                today={today}
                                loadDayStores={loadDayStores}
                                onShowDay={(date) => showRange(date, date)}
                            />
                        </>
                    )}
                </div>
            )}

            {priceHistory.history && (
                <PriceHistoryPanel
                    history={priceHistory.history}
                    onClose={priceHistory.close}
                />
            )}

        </main>
    );
}
