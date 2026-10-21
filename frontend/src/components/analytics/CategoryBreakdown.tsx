import { Link } from "react-router-dom";
import { Cell, Pie, PieChart, ResponsiveContainer, Tooltip } from "recharts";

import type { CategorySpent } from "../../services/analyticsService";
import { OTHER_COLOR, UNCATEGORIZED } from "../../utils/chartColors";
import { formatAmount, formatCategory, formatCompactAmount } from "../../utils/format";

interface CategoryBreakdownProps {
    categories: CategorySpent[];
    categoryColors: Map<string, string>;
    selected: string | null;
    onSelect: (category: string) => void;
}

const UNCATEGORIZED_NUDGE_SHARE = 10;

export default function CategoryBreakdown({
    categories,
    categoryColors,
    selected,
    onSelect,
}: CategoryBreakdownProps) {

    const categoryTotal =
        categories.reduce(
            (sum, category) => sum + category.totalSpent,
            0
        );

    const shareOf = (value: number) =>
        categoryTotal > 0 ? (value / categoryTotal) * 100 : 0;

    const colorOf = (category: string) =>
        categoryColors.get(category) ?? OTHER_COLOR;

    const uncategorizedShare =
        shareOf(categories.find((category) => category.category === UNCATEGORIZED)?.totalSpent ?? 0);

    return (
        <div className="rounded-2xl border border-gray-200 p-6">
            <h2 className="text-lg font-semibold text-gray-900">
                Spending by category
            </h2>

            {categories.length === 0 ? (
                <p className="mt-4 text-sm text-gray-500">
                    No category data yet.
                </p>
            ) : (
                <>
                    <div className="relative mt-4 h-44">
                        <ResponsiveContainer width="100%" height="100%">
                            <PieChart>
                                <Pie
                                    data={categories}
                                    dataKey="totalSpent"
                                    nameKey="category"
                                    innerRadius="62%"
                                    outerRadius="95%"
                                    paddingAngle={categories.length > 1 ? 1 : 0}
                                    stroke="#ffffff"
                                    strokeWidth={2}
                                    onClick={(_, index) => onSelect(categories[index].category)}
                                    className="cursor-pointer"
                                >
                                    {categories.map((category) => (
                                        <Cell
                                            key={category.category}
                                            fill={colorOf(category.category)}
                                            fillOpacity={selected && selected !== category.category ? 0.3 : 1}
                                        />
                                    ))}
                                </Pie>

                                <Tooltip
                                    wrapperStyle={{ zIndex: 10 }}
                                    content={({ active, payload }) => {
                                        const category = payload?.[0]?.payload as CategorySpent | undefined;

                                        return active && category ? (
                                            <div
                                                className="rounded-xl border-2 bg-white px-3 py-2 text-sm text-gray-900 shadow-lg"
                                                style={{ borderColor: colorOf(category.category) }}
                                            >
                                                <p className="font-semibold">
                                                    {formatCategory(category.category)}
                                                </p>

                                                <p className="text-gray-600 tabular-nums">
                                                    {formatAmount(category.totalSpent)} kr ({shareOf(category.totalSpent).toFixed(1)} %)
                                                </p>
                                            </div>
                                        ) : null;
                                    }}
                                />
                            </PieChart>
                        </ResponsiveContainer>

                        <div className="pointer-events-none absolute inset-0 flex flex-col items-center justify-center">
                            <span className="text-xs text-gray-500">
                                Total
                            </span>
                            <span className="text-lg font-bold text-gray-900">
                                {formatCompactAmount(categoryTotal)} kr
                            </span>
                        </div>
                    </div>

                    {uncategorizedShare > UNCATEGORIZED_NUDGE_SHARE && (
                        <p className="mt-4 flex gap-2 rounded-lg bg-amber-50 px-3 py-2 text-sm text-amber-900">
                            <span aria-hidden>⚠</span>
                            <span>
                                {uncategorizedShare.toFixed(0)} % of your spending has no category.{" "}
                                <Link
                                    to="/receipts"
                                    className="font-medium underline hover:no-underline"
                                >
                                    Categorize items
                                </Link>{" "}
                                for sharper insights.
                            </span>
                        </p>
                    )}

                    <ul className="mt-4 space-y-1">
                        {categories.map((category) => {
                            const share =
                                shareOf(category.totalSpent);

                            const isSelected =
                                selected === category.category;

                            return (
                                <li key={category.category}>
                                    <button
                                        type="button"
                                        aria-pressed={isSelected}
                                        onClick={() => onSelect(category.category)}
                                        className={`w-full rounded-lg px-2 py-1.5 text-left transition-opacity hover:bg-gray-50 focus-visible:outline-2 focus-visible:outline-indigo-500 ${
                                            isSelected ? "bg-indigo-50 hover:bg-indigo-50" : ""
                                        } ${selected && !isSelected ? "opacity-50 hover:opacity-100" : ""}`}
                                    >
                                        <span className="flex items-baseline justify-between gap-4 text-sm">
                                            <span className="flex items-center gap-2 font-medium text-gray-700">
                                                <span
                                                    aria-hidden
                                                    className="size-2.5 shrink-0 rounded-sm"
                                                    style={{ backgroundColor: colorOf(category.category) }}
                                                />
                                                {formatCategory(category.category)}
                                            </span>

                                            <span className="text-gray-900 tabular-nums">
                                                {formatAmount(category.totalSpent)} kr
                                            </span>
                                        </span>

                                        <span className="mt-1.5 block h-1.5 rounded-full bg-gray-100">
                                            <span
                                                className="block h-1.5 rounded-full"
                                                style={{
                                                    width: `${share}%`,
                                                    backgroundColor: colorOf(category.category),
                                                }}
                                            />
                                        </span>

                                        <span className="mt-1 block text-xs text-gray-500">
                                            {share.toFixed(1)} % · {category.itemCount} {category.itemCount === 1 ? "item" : "items"}
                                        </span>
                                    </button>
                                </li>
                            );
                        })}
                    </ul>
                </>
            )}
        </div>
    );
}
