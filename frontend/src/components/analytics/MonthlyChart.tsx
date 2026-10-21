import { useState } from "react";
import {
    Bar,
    CartesianGrid,
    Cell,
    ComposedChart,
    Line,
    ReferenceLine,
    ResponsiveContainer,
    Tooltip,
    XAxis,
    YAxis,
} from "recharts";

import type { MonthlyCategorySpent, MonthlySpent } from "../../services/analyticsService";
import {
    CHART_GRID,
    CHART_MUTED_TEXT,
    CHART_SURFACE,
    OTHER_COLOR,
    OTHER_LABEL,
} from "../../utils/chartColors";
import { formatAmount, formatCategory, formatCompactAmount, formatMonth } from "../../utils/format";
import { monthKeysBetween } from "../../utils/period";
import type { DateRange } from "../../utils/period";

type ChartMode = "total" | "category";

interface MonthlyChartProps {
    months: MonthlySpent[];
    monthCategories: MonthlyCategorySpent[];
    categoryColors: Map<string, string>;
    budgets: Map<string, number>;
    range: DateRange | null;
    highlight: DateRange | null;
    currentMonth: string;
    onSelectMonth: (month: string) => void;
}

interface ChartRow {
    month: string;
    label: string;
    totalSpent: number;
    itemTotal: number;
    segments: Record<string, number>;
    budget: number | null;
    inPeriod: boolean;
}

interface Series {
    name: string;
    color: string;
}

const COLOR_IN_PERIOD = "#6366f1";
const COLOR_CURRENT_MONTH = "#4338ca";
const COLOR_OUTSIDE_PERIOD = "#c7d2fe";
const COLOR_BUDGET = "#374151";
const COLOR_AVERAGE = "#898781";

const BUDGET_PLOT_LIMIT = 2;

export default function MonthlyChart({
    months,
    monthCategories,
    categoryColors,
    budgets,
    range,
    highlight,
    currentMonth,
    onSelectMonth,
}: MonthlyChartProps) {

    const [mode, setMode] =
        useState<ChartMode>("total");

    const rows =
        buildRows(months, monthCategories, categoryColors, budgets, range, highlight, currentMonth);

    const series: Series[] = [
        ...[...categoryColors]
            .filter(([name]) => rows.some((row) => row.segments[name]))
            .map(([name, color]) => ({ name, color })),
        ...(rows.some((row) => row.segments[OTHER_LABEL])
            ? [{ name: OTHER_LABEL, color: OTHER_COLOR }]
            : []),
    ];

    const valueOf = (row: ChartRow) =>
        mode === "total" ? row.totalSpent : row.itemTotal;

    const periodRows =
        rows.filter((row) => row.inPeriod);

    const average =
        periodRows.length >= 2
            ? periodRows.reduce((sum, row) => sum + valueOf(row), 0) / periodRows.length
            : null;

    const spendMax =
        Math.max(0, ...rows.map(valueOf));

    const plottedRows =
        rows.map((row) => ({
            ...row,
            plottedBudget:
                row.budget !== null && row.budget <= spendMax * BUDGET_PLOT_LIMIT
                    ? row.budget
                    : null,
        }));

    const hasBudget =
        plottedRows.some((row) => row.plottedBudget !== null);

    const hiddenBudget =
        plottedRows.find((row) => row.budget !== null && row.plottedBudget === null)?.budget ?? null;

    const hasMutedMonths =
        rows.length > periodRows.length;

    return (
        <section className="mt-8 max-w-5xl rounded-2xl bg-gray-50 p-6">
            <div className="flex flex-wrap items-center justify-between gap-3">
                <div>
                    <h2 className="text-lg font-semibold text-gray-900">
                        Spending by month
                    </h2>

                    <p className="mt-0.5 text-xs text-gray-500">
                        Click a month to zoom in{hasMutedMonths ? ". Darker bars are in the selected period." : "."}
                    </p>
                </div>

                <div
                    role="group"
                    aria-label="Chart view"
                    className="flex gap-1 rounded-lg bg-gray-200/70 p-0.5 text-sm"
                >
                    {(["total", "category"] as const).map((option) => (
                        <button
                            key={option}
                            type="button"
                            aria-pressed={mode === option}
                            onClick={() => setMode(option)}
                            className={`rounded-md px-2.5 py-1 font-medium ${
                                mode === option
                                    ? "bg-white text-gray-900 shadow-sm"
                                    : "text-gray-600 hover:text-gray-900"
                            }`}
                        >
                            {option === "total" ? "Total" : "By category"}
                        </button>
                    ))}
                </div>
            </div>

            <div className="mt-6 h-64 cursor-pointer">
                <ResponsiveContainer width="100%" height="100%">
                    <ComposedChart
                        data={plottedRows}
                        margin={{ top: 8, right: 4, bottom: 0, left: 0 }}
                        onClick={(state) => {
                            const row = rows[Number(state?.activeIndex)];

                            if (row) {
                                onSelectMonth(row.month);
                            }
                        }}
                    >
                        <CartesianGrid
                            vertical={false}
                            stroke={CHART_GRID}
                        />

                        <XAxis
                            dataKey="label"
                            tickLine={false}
                            axisLine={false}
                            tick={{ fontSize: 12, fill: CHART_MUTED_TEXT }}
                            minTickGap={8}
                        />

                        <YAxis
                            tickLine={false}
                            axisLine={false}
                            tick={{ fontSize: 12, fill: CHART_MUTED_TEXT }}
                            tickFormatter={(value: number) => formatCompactAmount(value)}
                            width={44}
                        />

                        <Tooltip
                            cursor={{ fill: "rgba(99, 102, 241, 0.08)" }}
                            content={({ active, payload }) => {
                                const row = payload?.[0]?.payload as ChartRow | undefined;

                                return active && row
                                    ? <MonthTooltip row={row} mode={mode} series={series} />
                                    : null;
                            }}
                        />

                        {mode === "total" ? (
                            <Bar
                                dataKey="totalSpent"
                                radius={[4, 4, 0, 0]}
                                maxBarSize={48}
                            >
                                {rows.map((row) => (
                                    <Cell
                                        key={row.month}
                                        fill={
                                            !row.inPeriod
                                                ? COLOR_OUTSIDE_PERIOD
                                                : row.month === currentMonth
                                                    ? COLOR_CURRENT_MONTH
                                                    : COLOR_IN_PERIOD
                                        }
                                    />
                                ))}
                            </Bar>
                        ) : (
                            series.map((item) => (
                                <Bar
                                    key={item.name}
                                    dataKey={(row: ChartRow) => row.segments[item.name] ?? 0}
                                    name={item.name}
                                    stackId="categories"
                                    fill={item.color}
                                    stroke={CHART_SURFACE}
                                    strokeWidth={1}
                                    maxBarSize={48}
                                >
                                    {rows.map((row) => (
                                        <Cell
                                            key={row.month}
                                            fillOpacity={row.inPeriod ? 1 : 0.35}
                                        />
                                    ))}
                                </Bar>
                            ))
                        )}

                        {average !== null && (
                            <ReferenceLine
                                y={average}
                                stroke={COLOR_AVERAGE}
                                strokeDasharray="4 4"
                                ifOverflow="extendDomain"
                            />
                        )}

                        {hasBudget && (
                            <Line
                                dataKey="plottedBudget"
                                type="linear"
                                stroke={COLOR_BUDGET}
                                strokeWidth={2}
                                dot={{ r: 3, fill: COLOR_BUDGET, strokeWidth: 0 }}
                                activeDot={false}
                                connectNulls={false}
                                isAnimationActive={false}
                            />
                        )}
                    </ComposedChart>
                </ResponsiveContainer>
            </div>

            <ul className="mt-4 flex flex-wrap gap-x-4 gap-y-1.5 text-xs text-gray-600">
                {mode === "category" && series.map((item) => (
                    <li
                        key={item.name}
                        className="flex items-center gap-1.5"
                    >
                        <span
                            aria-hidden
                            className="size-2.5 rounded-sm"
                            style={{ backgroundColor: item.color }}
                        />
                        {formatCategory(item.name)}
                    </li>
                ))}

                {average !== null && (
                    <li className="flex items-center gap-1.5">
                        <span
                            aria-hidden
                            className="w-4 border-t-2 border-dashed"
                            style={{ borderColor: COLOR_AVERAGE }}
                        />
                        Average {formatAmount(average)} kr / month
                    </li>
                )}

                {hasBudget && (
                    <li className="flex items-center gap-1.5">
                        <span
                            aria-hidden
                            className="w-4 border-t-2"
                            style={{ borderColor: COLOR_BUDGET }}
                        />
                        Budget after fixed expenses
                    </li>
                )}

                {hiddenBudget !== null && (
                    <li className="text-gray-500">
                        Budget of {formatAmount(hiddenBudget)} kr / month is well above this chart (hover a month to compare)
                    </li>
                )}
            </ul>

            {mode === "category" && (
                <p className="mt-2 text-xs text-gray-500">
                    Categories add up item prices, so a month can differ slightly from its receipt totals (discounts, deposits).
                </p>
            )}
        </section>
    );
}

function buildRows(
    months: MonthlySpent[],
    monthCategories: MonthlyCategorySpent[],
    categoryColors: Map<string, string>,
    budgets: Map<string, number>,
    range: DateRange | null,
    highlight: DateRange | null,
    currentMonth: string
): ChartRow[] {

    const spentByMonth =
        new Map(months.map((month) => [month.month, month.totalSpent]));

    const segmentsByMonth =
        new Map<string, Record<string, number>>();

    for (const entry of monthCategories) {
        const segments = segmentsByMonth.get(entry.month) ?? {};
        const series = categoryColors.has(entry.category) ? entry.category : OTHER_LABEL;

        segments[series] = (segments[series] ?? 0) + entry.totalSpent;
        segmentsByMonth.set(entry.month, segments);
    }

    const firstMonth =
        range?.from.slice(0, 7) ?? months[0]?.month ?? currentMonth;

    const lastDataMonth =
        months.at(-1)?.month ?? currentMonth;

    const lastMonth =
        range?.to.slice(0, 7)
        ?? (lastDataMonth > currentMonth ? lastDataMonth : currentMonth);

    return monthKeysBetween(firstMonth, lastMonth).map((month) => {
        const segments = segmentsByMonth.get(month) ?? {};

        return {
            month,
            label: formatMonth(month, "2-digit"),
            totalSpent: spentByMonth.get(month) ?? 0,
            itemTotal: Object.values(segments).reduce((sum, value) => sum + value, 0),
            segments,
            budget: budgets.get(month) ?? null,
            inPeriod:
                !highlight
                || (month >= highlight.from.slice(0, 7) && month <= highlight.to.slice(0, 7)),
        };
    });
}

function MonthTooltip({
    row,
    mode,
    series,
}: {
    row: ChartRow;
    mode: ChartMode;
    series: Series[];
}) {
    const spent =
        mode === "total" ? row.totalSpent : row.itemTotal;

    const budgetDifference =
        row.budget !== null ? row.budget - spent : null;

    return (
        <div className="min-w-48 rounded-xl border border-gray-200 bg-white px-3 py-2 text-sm shadow-lg">
            <p className="font-semibold text-gray-900">
                {formatMonth(row.month)}
            </p>

            {mode === "category" && (
                <ul className="mt-1.5 space-y-0.5">
                    {series
                        .filter((item) => row.segments[item.name])
                        .map((item) => (
                            <li
                                key={item.name}
                                className="flex items-center justify-between gap-4 text-gray-600"
                            >
                                <span className="flex items-center gap-1.5">
                                    <span
                                        aria-hidden
                                        className="size-2 rounded-sm"
                                        style={{ backgroundColor: item.color }}
                                    />
                                    {formatCategory(item.name)}
                                </span>

                                <span className="text-gray-900 tabular-nums">
                                    {formatAmount(row.segments[item.name])} kr
                                </span>
                            </li>
                        ))}
                </ul>
            )}

            <p className="mt-1.5 flex justify-between gap-4 text-gray-600">
                {mode === "category" ? "Total" : "Spent"}
                <span className="font-medium text-gray-900 tabular-nums">
                    {formatAmount(spent)} kr
                </span>
            </p>

            {budgetDifference !== null && (
                <p className="flex justify-between gap-4 text-gray-600">
                    Budget
                    <span className="text-gray-900 tabular-nums">
                        {formatAmount(row.budget!)} kr
                    </span>
                </p>
            )}

            {budgetDifference !== null && (
                <p className={`mt-1 text-xs font-medium ${budgetDifference >= 0 ? "text-emerald-700" : "text-red-600"}`}>
                    {budgetDifference >= 0
                        ? `${formatAmount(budgetDifference)} kr under budget`
                        : `${formatAmount(-budgetDifference)} kr over budget`}
                </p>
            )}
        </div>
    );
}
