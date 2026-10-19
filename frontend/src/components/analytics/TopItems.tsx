import { useState } from "react";
import type { CSSProperties } from "react";

import type { ItemSort, PricePoint, TopItem } from "../../services/analyticsService";
import { formatAmount, formatDate, formatPercent } from "../../utils/format";
import PriceHistoryPanel from "./PriceHistoryPanel";

interface TopItemsProps {
    bySpend: TopItem[];
    byCount: TopItem[];
    loadPriceHistory: (itemName: string) => Promise<PricePoint[]>;
}

export interface PriceHistoryState {
    item: TopItem;
    points: PricePoint[] | null;
    error: boolean;
}

const PRICE_CHANGE_THRESHOLD = 5;

function priceChange(
    item: TopItem
) {
    if (
        item.purchaseCount < 2
        || !item.averageUnitPrice
        || item.lastUnitPrice === null
    ) {
        return null;
    }

    return ((item.lastUnitPrice - item.averageUnitPrice) / item.averageUnitPrice) * 100;
}

export default function TopItems({
    bySpend,
    byCount,
    loadPriceHistory,
}: TopItemsProps) {

    const [sort, setSort] =
        useState<ItemSort>("spend");

    const [history, setHistory] =
        useState<PriceHistoryState | null>(null);

    const items =
        sort === "spend" ? bySpend : byCount;

    function openHistory(
        item: TopItem
    ) {
        setHistory({ item, points: null, error: false });

        loadPriceHistory(item.name)
            .then((points) => {
                setHistory((current) =>
                    current?.item === item ? { item, points, error: false } : current
                );
            })
            .catch(() => {
                setHistory((current) =>
                    current?.item === item ? { item, points: null, error: true } : current
                );
            });
    }

    return (
        <section className="mt-8 max-w-5xl rounded-2xl border border-gray-200 p-6">
            <div className="flex flex-wrap items-center justify-between gap-3">
                <div>
                    <h2 className="text-lg font-semibold text-gray-900">
                        Top items
                    </h2>

                    <p className="mt-0.5 text-xs text-gray-500">
                        Click an item to see how its price has changed.
                    </p>
                </div>

                <div
                    role="group"
                    aria-label="Sort items by"
                    className="flex gap-1 rounded-lg bg-gray-100 p-0.5 text-sm"
                >
                    {(["spend", "count"] as const).map((option) => (
                        <button
                            key={option}
                            type="button"
                            aria-pressed={sort === option}
                            onClick={() => setSort(option)}
                            className={`rounded-md px-2.5 py-1 font-medium ${
                                sort === option
                                    ? "bg-white text-gray-900 shadow-sm"
                                    : "text-gray-600 hover:text-gray-900"
                            }`}
                        >
                            {option === "spend" ? "Most spent" : "Most often"}
                        </button>
                    ))}
                </div>
            </div>

            {items.length === 0 ? (
                <p className="mt-4 text-sm text-gray-500">
                    No items in this period.
                </p>
            ) : (
                <ol
                    className="mt-4 grid gap-x-8 md:grid-flow-col md:grid-cols-2 md:grid-rows-[repeat(var(--rows),auto)]"
                    style={{ "--rows": Math.ceil(items.length / 2) } as CSSProperties}
                >
                    {items.map((item, index) => (
                        <li
                            key={item.name}
                            className="border-b border-gray-100"
                        >
                            <button
                                type="button"
                                onClick={() => openHistory(item)}
                                className="flex w-full items-center gap-3 py-2.5 text-left hover:bg-gray-50 focus-visible:outline-2 focus-visible:outline-indigo-500"
                            >
                                <span className="w-5 shrink-0 text-right text-xs text-gray-400 tabular-nums">
                                    {index + 1}
                                </span>

                                <span className="min-w-0 flex-1">
                                    <span className="block truncate text-sm font-medium text-gray-800">
                                        {item.name}
                                    </span>

                                    <span className="block text-xs text-gray-500">
                                        {item.purchaseCount}× · {item.averageUnitPrice !== null ? `${formatAmount(item.averageUnitPrice)} kr avg` : "–"}
                                        {item.lastPurchased && ` · last ${formatDate(item.lastPurchased)}`}
                                    </span>
                                </span>

                                <PriceBadge item={item} />

                                <span className="shrink-0 text-right text-sm text-gray-900 tabular-nums">
                                    {sort === "spend"
                                        ? `${formatAmount(item.totalSpent)} kr`
                                        : `${item.purchaseCount}×`}
                                </span>
                            </button>
                        </li>
                    ))}
                </ol>
            )}

            {history && (
                <PriceHistoryPanel
                    history={history}
                    onClose={() => setHistory(null)}
                />
            )}
        </section>
    );
}

function PriceBadge({
    item,
}: {
    item: TopItem;
}) {
    const change =
        priceChange(item);

    if (change === null || Math.abs(change) < PRICE_CHANGE_THRESHOLD) {
        return null;
    }

    const isUp =
        change > 0;

    return (
        <span
            title={`Last paid ${formatAmount(item.lastUnitPrice!)} kr vs average ${formatAmount(item.averageUnitPrice!)} kr`}
            className={`shrink-0 rounded-full px-2 py-0.5 text-xs font-medium ${
                isUp ? "bg-red-50 text-red-700" : "bg-emerald-50 text-emerald-700"
            }`}
        >
            {isUp ? "▲" : "▼"} {formatPercent(Math.abs(change))}
        </span>
    );
}
