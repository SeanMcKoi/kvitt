import {
    Bar,
    BarChart,
    CartesianGrid,
    Cell,
    ResponsiveContainer,
    Tooltip,
    XAxis,
    YAxis,
} from "recharts";

import type { MonthlySpent } from "../../services/analyticsService";
import { formatAmount, formatCompactAmount, formatMonth } from "../../utils/format";
import { monthKeysBetween } from "../../utils/period";
import type { DateRange } from "../../utils/period";

interface MonthlyChartProps {
    months: MonthlySpent[];
    range: DateRange | null;
    highlight: DateRange | null;
    currentMonth: string;
}

const COLOR_IN_PERIOD = "#6366f1";
const COLOR_CURRENT_MONTH = "#4338ca";
const COLOR_OUTSIDE_PERIOD = "#c7d2fe";

export default function MonthlyChart({
    months,
    range,
    highlight,
    currentMonth,
}: MonthlyChartProps) {

    const spentByMonth =
        new Map(months.map((month) => [month.month, month.totalSpent]));

    const firstMonth =
        range?.from.slice(0, 7) ?? months[0]?.month ?? currentMonth;

    const lastDataMonth =
        months.at(-1)?.month ?? currentMonth;

    const lastMonth =
        range?.to.slice(0, 7)
        ?? (lastDataMonth > currentMonth ? lastDataMonth : currentMonth);

    const data =
        monthKeysBetween(firstMonth, lastMonth).map((month) => ({
            month,
            label: formatMonth(month, "2-digit"),
            totalSpent: spentByMonth.get(month) ?? 0,
            inPeriod:
                !highlight
                || (month >= highlight.from.slice(0, 7) && month <= highlight.to.slice(0, 7)),
        }));

    const hasMutedMonths =
        data.some((month) => !month.inPeriod);

    return (
        <section className="mt-8 max-w-5xl rounded-2xl bg-gray-50 p-6">
            <div className="flex flex-wrap items-baseline justify-between gap-2">
                <h2 className="text-lg font-semibold text-gray-900">
                    Spending by month
                </h2>

                {hasMutedMonths && (
                    <p className="text-xs text-gray-500">
                        Darker bars are in the selected period
                    </p>
                )}
            </div>

            <div className="mt-6 h-60">
                <ResponsiveContainer width="100%" height="100%">
                    <BarChart
                        data={data}
                        margin={{ top: 4, right: 4, bottom: 0, left: 0 }}
                    >
                        <CartesianGrid
                            vertical={false}
                            stroke="#e5e7eb"
                        />

                        <XAxis
                            dataKey="label"
                            tickLine={false}
                            axisLine={false}
                            tick={{ fontSize: 12, fill: "#6b7280" }}
                            minTickGap={8}
                        />

                        <YAxis
                            tickLine={false}
                            axisLine={false}
                            tick={{ fontSize: 12, fill: "#6b7280" }}
                            tickFormatter={(value: number) => formatCompactAmount(value)}
                            width={44}
                        />

                        <Tooltip
                            cursor={{ fill: "rgba(99, 102, 241, 0.08)" }}
                            formatter={(value) => [`${formatAmount(Number(value))} kr`, "Spent"]}
                            labelFormatter={(_, payload) => {
                                const month = payload?.[0]?.payload?.month;
                                return month ? formatMonth(month) : "";
                            }}
                            contentStyle={{
                                borderRadius: 12,
                                borderColor: "#e5e7eb",
                                fontSize: 13,
                            }}
                        />

                        <Bar
                            dataKey="totalSpent"
                            radius={[6, 6, 0, 0]}
                            maxBarSize={48}
                        >
                            {data.map((month) => (
                                <Cell
                                    key={month.month}
                                    fill={
                                        !month.inPeriod
                                            ? COLOR_OUTSIDE_PERIOD
                                            : month.month === currentMonth
                                                ? COLOR_CURRENT_MONTH
                                                : COLOR_IN_PERIOD
                                    }
                                />
                            ))}
                        </Bar>
                    </BarChart>
                </ResponsiveContainer>
            </div>
        </section>
    );
}
