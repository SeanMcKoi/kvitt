import type { SpendingSummary } from "../../services/analyticsService";
import { formatAmount, formatDateRange, formatPercent } from "../../utils/format";
import type { DateRange } from "../../utils/period";

interface KpiCardsProps {
    summary: SpendingSummary;
    previousSummary: SpendingSummary | null;
    previousRange: DateRange | null;
}

interface Metric {
    label: string;
    value: number;
    previous: number | null;
    format: (value: number) => string;
    lowerIsBetter: boolean;
}

function averagePerReceipt(
    summary: SpendingSummary
) {
    return summary.receiptCount > 0
        ? summary.totalSpent / summary.receiptCount
        : 0;
}

const formatKroner =
    (value: number) => `${formatAmount(value)} kr`;

const formatCount =
    (value: number) => value.toLocaleString("no-NO");

export default function KpiCards({
    summary,
    previousSummary,
    previousRange,
}: KpiCardsProps) {

    const metrics: Metric[] = [
        {
            label: "Total spent",
            value: summary.totalSpent,
            previous: previousSummary?.totalSpent ?? null,
            format: formatKroner,
            lowerIsBetter: true,
        },
        {
            label: "Receipts",
            value: summary.receiptCount,
            previous: previousSummary?.receiptCount ?? null,
            format: formatCount,
            lowerIsBetter: false,
        },
        {
            label: "Average per receipt",
            value: averagePerReceipt(summary),
            previous: previousSummary ? averagePerReceipt(previousSummary) : null,
            format: formatKroner,
            lowerIsBetter: true,
        },
        {
            label: "Items bought",
            value: summary.itemCount,
            previous: previousSummary?.itemCount ?? null,
            format: formatCount,
            lowerIsBetter: false,
        },
    ];

    const comparisonLabel =
        previousRange
            ? `vs ${formatDateRange(previousRange.from, previousRange.to)}`
            : null;

    return (
        <section className="grid max-w-5xl grid-cols-2 gap-3 sm:gap-4 lg:grid-cols-4">
            {metrics.map((metric) => (
                <div
                    key={metric.label}
                    className="rounded-2xl border border-gray-200 p-4 sm:p-6"
                >
                    <p className="text-sm font-medium text-gray-500">
                        {metric.label}
                    </p>

                    <p className="mt-2 text-xl font-bold text-gray-900 sm:text-2xl">
                        {metric.format(metric.value)}
                    </p>

                    {metric.previous !== null && (
                        <Delta
                            metric={metric}
                            previous={metric.previous}
                            comparisonLabel={comparisonLabel}
                        />
                    )}
                </div>
            ))}
        </section>
    );
}

function Delta({
    metric,
    previous,
    comparisonLabel,
}: {
    metric: Metric;
    previous: number;
    comparisonLabel: string | null;
}) {
    const title =
        `Previous period: ${metric.format(previous)}`;

    if (previous === 0) {
        return (
            <p
                title={title}
                className="mt-2 text-xs text-gray-500"
            >
                {metric.value > 0 ? "Nothing in the previous period" : "Same as previous period"}
            </p>
        );
    }

    const change =
        ((metric.value - previous) / previous) * 100;

    const isFlat =
        Math.abs(change) < 0.05;

    const isIncrease =
        change > 0;

    const tone =
        isFlat || !metric.lowerIsBetter
            ? "text-gray-600"
            : isIncrease
                ? "text-red-600"
                : "text-emerald-600";

    return (
        <p
            title={title}
            className="mt-2 text-xs text-gray-500"
        >
            <span className={`font-semibold ${tone}`}>
                {isFlat
                    ? "No change"
                    : `${isIncrease ? "▲" : "▼"} ${formatPercent(Math.abs(change))}`}
            </span>

            {comparisonLabel && (
                <span>
                    {" "}{comparisonLabel}
                </span>
            )}
        </p>
    );
}
