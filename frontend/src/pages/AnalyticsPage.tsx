import { useMemo } from "react";
import { useSearchParams } from "react-router-dom";

import type { User } from "../types/auth";
import { useAnalytics } from "../hooks/useAnalytics";
import type { AnalyticsQuery } from "../hooks/useAnalytics";

import AnalyticsSkeleton from "../components/analytics/AnalyticsSkeleton";
import CategoryBreakdown from "../components/analytics/CategoryBreakdown";
import KpiCards from "../components/analytics/KpiCards";
import MonthlyChart from "../components/analytics/MonthlyChart";
import PeriodPicker from "../components/analytics/PeriodPicker";
import StoreTable from "../components/analytics/StoreTable";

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
            filter: { ...period.range },
            previous: period.previous ? { ...period.previous } : null,
            chart: { ...trendRange },
        }),
        [period, trendRange]
    );

    const {
        data,
        error,
        isLoading,
        isRefreshing,
    } = useAnalytics(user.id, token, query);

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

    const hasData =
        (data?.summary.receiptCount ?? 0) > 0;

    return (
        <main className="min-h-full rounded-3xl bg-white px-6 py-8 shadow-sm sm:px-8">

            <header className="mb-8 flex max-w-5xl flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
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
                    <KpiCards
                        summary={data.summary}
                        previousSummary={data.previousSummary}
                        previousRange={period.previous}
                    />

                    {!hasData && (
                        <section className="mt-8 max-w-5xl rounded-2xl bg-gray-50 p-6">
                            {period.range ? (
                                <div className="flex flex-wrap items-center justify-between gap-4">
                                    <p className="text-gray-500">
                                        No receipts in this period.
                                    </p>

                                    <button
                                        type="button"
                                        onClick={() => handlePresetChange("all")}
                                        className="rounded-lg bg-white px-3 py-1.5 text-sm font-medium text-indigo-700 shadow-sm hover:bg-indigo-50"
                                    >
                                        Show all time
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
                                range={trendRange}
                                highlight={period.range}
                                currentMonth={today.slice(0, 7)}
                            />

                            <section className="mt-8 grid max-w-5xl gap-4 lg:grid-cols-2">
                                <CategoryBreakdown
                                    categories={data.categories}
                                />

                                <StoreTable
                                    stores={data.stores}
                                />
                            </section>
                        </>
                    )}
                </div>
            )}

        </main>
    );
}
