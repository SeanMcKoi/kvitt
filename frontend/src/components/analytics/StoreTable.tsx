import { useState } from "react";

import type { StoreSpent } from "../../services/analyticsService";
import { formatAmount, formatDate } from "../../utils/format";

interface StoreTableProps {
    stores: StoreSpent[];
    selected: string | null;
    onSelect: (store: string) => void;
}

type SortKey = "storeName" | "receiptCount" | "averageBasket" | "lastVisit" | "totalSpent";

interface StoreRow extends StoreSpent {
    averageBasket: number;
}

const COLUMNS: { key: SortKey; label: string; numeric: boolean; wideOnly: boolean }[] = [
    { key: "storeName", label: "Store", numeric: false, wideOnly: false },
    { key: "receiptCount", label: "Visits", numeric: true, wideOnly: false },
    { key: "averageBasket", label: "Avg basket", numeric: true, wideOnly: true },
    { key: "lastVisit", label: "Last visit", numeric: true, wideOnly: true },
    { key: "totalSpent", label: "Spent", numeric: true, wideOnly: false },
];

const COLLAPSED_ROWS = 8;

export default function StoreTable({
    stores,
    selected,
    onSelect,
}: StoreTableProps) {

    const [sort, setSort] =
        useState<{ key: SortKey; descending: boolean }>({ key: "totalSpent", descending: true });

    const [isExpanded, setIsExpanded] =
        useState(false);

    const rows: StoreRow[] =
        stores
            .map((store) => ({
                ...store,
                averageBasket: store.receiptCount > 0 ? store.totalSpent / store.receiptCount : 0,
            }))
            .sort((a, b) => {
                const left = a[sort.key] ?? "";
                const right = b[sort.key] ?? "";
                const order = left < right ? -1 : left > right ? 1 : 0;
                return sort.descending ? -order : order;
            });

    const visibleRows =
        isExpanded ? rows : rows.slice(0, COLLAPSED_ROWS);

    function handleSort(
        key: SortKey
    ) {
        setSort((current) =>
            current.key === key
                ? { key, descending: !current.descending }
                : { key, descending: key !== "storeName" }
        );
    }

    return (
        <div className="rounded-2xl border border-gray-200 p-6">
            <h2 className="text-lg font-semibold text-gray-900">
                Stores
            </h2>

            {stores.length === 0 ? (
                <p className="mt-4 text-sm text-gray-500">
                    No store data yet.
                </p>
            ) : (
                <>
                    <table className="mt-4 w-full text-sm">
                        <thead>
                            <tr className="border-b border-gray-200 text-gray-500">
                                {COLUMNS.map((column) => {
                                    const isSorted =
                                        sort.key === column.key;

                                    return (
                                        <th
                                            key={column.key}
                                            aria-sort={isSorted ? (sort.descending ? "descending" : "ascending") : undefined}
                                            className={`pb-2 font-medium ${column.numeric ? "pl-3 text-right" : "text-left"} ${
                                                column.wideOnly ? "hidden sm:table-cell" : ""
                                            }`}
                                        >
                                            <button
                                                type="button"
                                                onClick={() => handleSort(column.key)}
                                                className={`inline-flex items-center gap-1 whitespace-nowrap hover:text-gray-900 ${
                                                    isSorted ? "text-gray-900" : ""
                                                }`}
                                            >
                                                {column.label}
                                                <span
                                                    aria-hidden
                                                    className={`text-[10px] ${isSorted ? "" : "invisible"}`}
                                                >
                                                    {sort.descending ? "▼" : "▲"}
                                                </span>
                                            </button>
                                        </th>
                                    );
                                })}
                            </tr>
                        </thead>

                        <tbody>
                            {visibleRows.map((store) => {
                                const isSelected =
                                    !!store.storeName && store.storeName === selected;

                                return (
                                    <tr
                                        key={store.storeName ?? ""}
                                        className={`border-b border-gray-100 last:border-0 ${
                                            isSelected ? "bg-indigo-50" : ""
                                        } ${selected && !isSelected ? "opacity-50" : ""}`}
                                    >
                                        <td className="py-2.5 pr-2">
                                            {store.storeName ? (
                                                <button
                                                    type="button"
                                                    aria-pressed={isSelected}
                                                    onClick={() => onSelect(store.storeName)}
                                                    className="text-left font-medium text-gray-700 hover:text-indigo-700 hover:underline focus-visible:outline-2 focus-visible:outline-indigo-500"
                                                >
                                                    {store.storeName}
                                                </button>
                                            ) : (
                                                <span className="font-medium text-gray-500">
                                                    Unknown store
                                                </span>
                                            )}
                                        </td>

                                        <td className="py-2.5 pl-3 text-right text-gray-500 tabular-nums">
                                            {store.receiptCount}
                                        </td>

                                        <td className="hidden py-2.5 pl-3 text-right text-gray-500 tabular-nums sm:table-cell">
                                            {formatAmount(store.averageBasket)}
                                        </td>

                                        <td className="hidden py-2.5 pl-3 text-right whitespace-nowrap text-gray-500 sm:table-cell">
                                            {store.lastVisit ? formatDate(store.lastVisit) : "–"}
                                        </td>

                                        <td className="py-2.5 pl-3 text-right whitespace-nowrap text-gray-900 tabular-nums">
                                            {formatAmount(store.totalSpent)} kr
                                        </td>
                                    </tr>
                                );
                            })}
                        </tbody>
                    </table>

                    {rows.length > COLLAPSED_ROWS && (
                        <button
                            type="button"
                            onClick={() => setIsExpanded((current) => !current)}
                            className="mt-3 text-sm font-medium text-indigo-700 hover:text-indigo-900"
                        >
                            {isExpanded ? "Show fewer" : `Show all ${rows.length} stores`}
                        </button>
                    )}
                </>
            )}
        </div>
    );
}
