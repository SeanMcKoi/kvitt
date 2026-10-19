import { useEffect, useRef } from "react";
import {
    CartesianGrid,
    Line,
    LineChart,
    ResponsiveContainer,
    Tooltip,
    XAxis,
    YAxis,
} from "recharts";

import type { PricePoint } from "../../services/analyticsService";
import { CATEGORY_COLORS, CHART_GRID, CHART_MUTED_TEXT } from "../../utils/chartColors";
import { formatAmount, formatDate, formatPercent } from "../../utils/format";
import { parseIsoDate, toIsoDate } from "../../utils/period";
import type { PriceHistoryState } from "../../hooks/usePriceHistory";

interface PriceHistoryPanelProps {
    history: PriceHistoryState;
    onClose: () => void;
}

interface StoreStats {
    store: string;
    color: string;
    purchases: number;
    averagePrice: number;
    lastPrice: number;
}

interface ChartRow {
    time: number;
    prices: Record<string, number>;
}

const UNKNOWN_STORE = "Unknown store";

export default function PriceHistoryPanel({
    history,
    onClose,
}: PriceHistoryPanelProps) {

    const closeRef =
        useRef<HTMLButtonElement>(null);

    const onCloseRef =
        useRef(onClose);

    useEffect(() => {
        onCloseRef.current = onClose;
    });

    useEffect(() => {
        closeRef.current?.focus();

        function handleKeyDown(
            event: KeyboardEvent
        ) {
            if (event.key === "Escape") {
                onCloseRef.current();
            }
        }

        window.addEventListener("keydown", handleKeyDown);

        return () => window.removeEventListener("keydown", handleKeyDown);
    }, []);

    const { itemName, points, error } = history;

    return (
        <div className="fixed inset-0 z-50 flex justify-end">
            <div
                aria-hidden
                onClick={onClose}
                className="absolute inset-0 bg-gray-900/30"
            />

            <div
                role="dialog"
                aria-modal="true"
                aria-labelledby="price-history-title"
                className="relative flex h-full w-full max-w-lg flex-col overflow-y-auto bg-white p-6 shadow-xl"
            >
                <div className="flex items-start justify-between gap-4">
                    <div className="min-w-0">
                        <p className="text-xs font-medium tracking-wide text-gray-500 uppercase">
                            Price history
                        </p>

                        <h2
                            id="price-history-title"
                            className="mt-1 text-xl font-bold break-words text-gray-900"
                        >
                            {itemName}
                        </h2>
                    </div>

                    <button
                        ref={closeRef}
                        type="button"
                        onClick={onClose}
                        aria-label="Close price history"
                        className="flex size-8 shrink-0 items-center justify-center rounded-full text-lg text-gray-500 hover:bg-gray-100 hover:text-gray-900"
                    >
                        ×
                    </button>
                </div>

                {error ? (
                    <p className="mt-6 text-sm text-red-600">
                        Could not load the price history.
                    </p>
                ) : points === null ? (
                    <div className="mt-6 h-56 animate-pulse rounded-xl bg-gray-100" />
                ) : points.length === 0 ? (
                    <p className="mt-6 text-sm text-gray-500">
                        No dated purchases of this item yet.
                    </p>
                ) : (
                    <PriceHistoryContent points={points} />
                )}

                <p className="mt-auto pt-6 text-xs text-gray-500">
                    Covers every purchase, regardless of the period and filters on the page. Items are matched by name, so differently written names count as different items.
                </p>
            </div>
        </div>
    );
}

function PriceHistoryContent({
    points,
}: {
    points: PricePoint[];
}) {
    const stats =
        storeStats(points);

    const storeCount =
        new Set(points.map((point) => point.storeName || UNKNOWN_STORE)).size;

    const first =
        points[0];

    const last =
        points.at(-1)!;

    const overallChange =
        points.length >= 2 && first.unitPrice > 0
            ? ((last.unitPrice - first.unitPrice) / first.unitPrice) * 100
            : null;

    const cheapest =
        stats.length >= 2
            ? stats.reduce((best, store) => store.averagePrice < best.averagePrice ? store : best)
            : null;

    const rows =
        chartRows(points);

    return (
        <>
            <dl className="mt-6 grid grid-cols-2 gap-3">
                <div className="rounded-xl bg-gray-50 p-3">
                    <dt className="text-xs text-gray-500">
                        Last paid
                    </dt>
                    <dd className="mt-1 text-lg font-bold text-gray-900">
                        {formatAmount(last.unitPrice)} kr
                    </dd>
                    <dd className="text-xs text-gray-500">
                        {formatDate(last.date)}
                    </dd>
                </div>

                <div className="rounded-xl bg-gray-50 p-3">
                    <dt className="text-xs text-gray-500">
                        Since first purchase
                    </dt>
                    <dd className="mt-1 text-lg font-bold text-gray-900">
                        {overallChange === null
                            ? "–"
                            : Math.abs(overallChange) < 0.05
                                ? "No change"
                                : `${overallChange > 0 ? "▲" : "▼"} ${formatPercent(Math.abs(overallChange))}`}
                    </dd>
                    {overallChange !== null && (
                        <dd className="text-xs text-gray-500">
                            from {formatAmount(first.unitPrice)} kr, {formatDate(first.date)}
                        </dd>
                    )}
                </div>
            </dl>

            {cheapest && (
                <p className="mt-4 rounded-lg bg-emerald-50 px-3 py-2 text-sm text-emerald-900">
                    <span aria-hidden>✓ </span>
                    Cheapest at <span className="font-semibold">{cheapest.store}</span>, {formatAmount(cheapest.averagePrice)} kr on average.
                </p>
            )}

            {points.length >= 2 ? (
                <div className="mt-6 h-56">
                    <ResponsiveContainer width="100%" height="100%">
                        <LineChart
                            data={rows}
                            margin={{ top: 8, right: 8, bottom: 0, left: 0 }}
                        >
                            <CartesianGrid
                                vertical={false}
                                stroke={CHART_GRID}
                            />

                            <XAxis
                                dataKey="time"
                                type="number"
                                scale="time"
                                domain={["dataMin", "dataMax"]}
                                tickLine={false}
                                axisLine={false}
                                tick={{ fontSize: 11, fill: CHART_MUTED_TEXT }}
                                tickFormatter={(time: number) => formatDate(toIsoDate(new Date(time)))}
                                minTickGap={24}
                            />

                            <YAxis
                                tickLine={false}
                                axisLine={false}
                                tick={{ fontSize: 11, fill: CHART_MUTED_TEXT }}
                                tickFormatter={(value: number) => formatAmount(value)}
                                domain={["auto", "auto"]}
                                width={56}
                            />

                            <Tooltip
                                labelFormatter={(time) => formatDate(toIsoDate(new Date(Number(time))))}
                                formatter={(value, name) => [`${formatAmount(Number(value))} kr`, name]}
                                contentStyle={{ borderRadius: 12, borderColor: "#e5e7eb", fontSize: 13 }}
                            />

                            {stats.map((store) => (
                                <Line
                                    key={store.store}
                                    name={store.store}
                                    dataKey={(row: ChartRow) => row.prices[store.store]}
                                    stroke={store.color}
                                    strokeWidth={2}
                                    dot={{ r: 4, fill: store.color, strokeWidth: 0 }}
                                    connectNulls
                                    isAnimationActive={false}
                                />
                            ))}
                        </LineChart>
                    </ResponsiveContainer>
                </div>
            ) : (
                <p className="mt-6 text-sm text-gray-500">
                    Bought once so far. Buy it again to see how the price moves.
                </p>
            )}

            {storeCount > stats.length && (
                <p className="mt-4 text-xs text-gray-500">
                    Showing the {stats.length} stores you buy it at most often, out of {storeCount}.
                </p>
            )}

            <table className="mt-6 w-full text-sm">
                <thead>
                    <tr className="border-b border-gray-200 text-left text-gray-500">
                        <th className="pb-2 font-medium">Store</th>
                        <th className="pb-2 pl-3 text-right font-medium">Bought</th>
                        <th className="pb-2 pl-3 text-right font-medium">Avg price</th>
                        <th className="pb-2 pl-3 text-right font-medium">Last price</th>
                    </tr>
                </thead>

                <tbody>
                    {stats.map((store) => (
                        <tr
                            key={store.store}
                            className="border-b border-gray-100 last:border-0"
                        >
                            <td className="py-2">
                                <span className="flex items-center gap-2 text-gray-700">
                                    <span
                                        aria-hidden
                                        className="size-2.5 shrink-0 rounded-full"
                                        style={{ backgroundColor: store.color }}
                                    />
                                    {store.store}
                                </span>
                            </td>
                            <td className="py-2 pl-3 text-right text-gray-500 tabular-nums">
                                {store.purchases}×
                            </td>
                            <td className="py-2 pl-3 text-right text-gray-900 tabular-nums">
                                {formatAmount(store.averagePrice)}
                            </td>
                            <td className="py-2 pl-3 text-right text-gray-900 tabular-nums">
                                {formatAmount(store.lastPrice)}
                            </td>
                        </tr>
                    ))}
                </tbody>
            </table>
        </>
    );
}

function storeStats(
    points: PricePoint[]
): StoreStats[] {
    const byStore =
        new Map<string, PricePoint[]>();

    for (const point of points) {
        const store = point.storeName || UNKNOWN_STORE;
        byStore.set(store, [...(byStore.get(store) ?? []), point]);
    }

    return [...byStore]
        .sort(([, a], [, b]) => b.length - a.length)
        .slice(0, CATEGORY_COLORS.length)
        .map(([store, storePoints], index) => ({
            store,
            color: CATEGORY_COLORS[index],
            purchases: storePoints.length,
            averagePrice:
                storePoints.reduce((sum, point) => sum + point.unitPrice, 0) / storePoints.length,
            lastPrice: storePoints.at(-1)!.unitPrice,
        }));
}

function chartRows(
    points: PricePoint[]
): ChartRow[] {
    const rows =
        new Map<string, ChartRow>();

    for (const point of points) {
        const row = rows.get(point.date)
            ?? { time: parseIsoDate(point.date).getTime(), prices: {} };

        row.prices[point.storeName || UNKNOWN_STORE] = point.unitPrice;
        rows.set(point.date, row);
    }

    return [...rows.values()];
}
