import { Link } from "react-router-dom";

import { formatAmount, formatDate } from "../../utils/format";
import { parseIsoDate, toIsoDate } from "../../utils/period";

interface ForecastCardProps {
    spentSoFar: number;
    budget: number | null;
    today: string;
}

const EARLY_MONTH_DAYS = 5;

export default function ForecastCard({
    spentSoFar,
    budget,
    today,
}: ForecastCardProps) {

    const date =
        parseIsoDate(today);

    const day =
        date.getDate();

    const lastDay =
        new Date(date.getFullYear(), date.getMonth() + 1, 0);

    const daysInMonth =
        lastDay.getDate();

    const daysLeft =
        daysInMonth - day + 1;

    const projected =
        (spentSoFar / day) * daysInMonth;

    const hasBudget =
        budget !== null && budget > 0;

    const scaleMax =
        Math.max(projected, hasBudget ? budget : 0, 1) * 1.05;

    const percentOf = (value: number) =>
        `${Math.min(100, (value / scaleMax) * 100)}%`;

    return (
        <section className="mt-6 max-w-5xl rounded-2xl border border-gray-200 p-6">
            <div className="flex flex-wrap items-baseline justify-between gap-2">
                <h2 className="text-lg font-semibold text-gray-900">
                    This month
                </h2>

                <p className="text-xs text-gray-500">
                    Straight-line estimate from your pace so far
                </p>
            </div>

            <p className="mt-2 text-sm text-gray-600">
                <span className="font-semibold text-gray-900">{formatAmount(spentSoFar)} kr</span>
                {" "}spent in {day} {day === 1 ? "day" : "days"}. On pace for about{" "}
                <span className="font-semibold text-gray-900">{formatAmount(projected)} kr</span>
                {" "}by {formatDate(toIsoDate(lastDay), false).replace(/\.$/, "")}.
            </p>

            <div
                className="relative mt-4 h-3 rounded-full bg-gray-100"
                role="img"
                aria-label={
                    hasBudget
                        ? `Spent ${formatAmount(spentSoFar)} kr, projected ${formatAmount(projected)} kr, budget ${formatAmount(budget)} kr`
                        : `Spent ${formatAmount(spentSoFar)} kr, projected ${formatAmount(projected)} kr`
                }
            >
                <div
                    className="absolute inset-y-0 left-0 rounded-full bg-indigo-200"
                    style={{ width: percentOf(projected) }}
                />

                <div
                    className="absolute inset-y-0 left-0 rounded-full bg-indigo-600"
                    style={{ width: percentOf(spentSoFar) }}
                />

                {hasBudget && (
                    <div
                        className="absolute -inset-y-1 w-0.5 rounded-full bg-gray-900"
                        style={{ left: percentOf(budget) }}
                    />
                )}
            </div>

            <ul className="mt-2 flex flex-wrap gap-x-4 gap-y-1 text-xs text-gray-600">
                <li className="flex items-center gap-1.5">
                    <span aria-hidden className="size-2.5 rounded-sm bg-indigo-600" />
                    Spent so far
                </li>
                <li className="flex items-center gap-1.5">
                    <span aria-hidden className="size-2.5 rounded-sm bg-indigo-200" />
                    Projected
                </li>
                {hasBudget && (
                    <li className="flex items-center gap-1.5">
                        <span aria-hidden className="h-3 w-0.5 rounded-full bg-gray-900" />
                        Budget after fixed expenses ({formatAmount(budget)} kr)
                    </li>
                )}
            </ul>

            {hasBudget ? (
                <BudgetStatus
                    spentSoFar={spentSoFar}
                    projected={projected}
                    budget={budget}
                    daysLeft={daysLeft}
                />
            ) : (
                <p className="mt-4 text-sm text-gray-600">
                    <Link
                        to="/budget"
                        className="font-medium text-indigo-700 hover:text-indigo-900"
                    >
                        Set a monthly budget
                    </Link>
                    {" "}to see whether you're on track.
                </p>
            )}

            {day < EARLY_MONTH_DAYS && (
                <p className="mt-2 text-xs text-gray-500">
                    It's early in the month, so this estimate will move a lot.
                </p>
            )}
        </section>
    );
}

function BudgetStatus({
    spentSoFar,
    projected,
    budget,
    daysLeft,
}: {
    spentSoFar: number;
    projected: number;
    budget: number;
    daysLeft: number;
}) {
    const remaining =
        budget - spentSoFar;

    if (remaining < 0) {
        return (
            <p className="mt-4 text-sm font-medium text-red-700">
                <span aria-hidden>⚠ </span>
                Already {formatAmount(-remaining)} kr over budget.
            </p>
        );
    }

    const isOnTrack =
        projected <= budget;

    return (
        <div className="mt-4 text-sm">
            <p className={`font-medium ${isOnTrack ? "text-emerald-700" : "text-red-700"}`}>
                <span aria-hidden>{isOnTrack ? "✓ " : "⚠ "}</span>
                {isOnTrack
                    ? `On track: about ${formatAmount(budget - projected)} kr under budget.`
                    : `Heading about ${formatAmount(projected - budget)} kr over budget.`}
            </p>

            <p className="mt-0.5 text-gray-600">
                That leaves about {formatAmount(remaining / daysLeft)} kr a day, today included, to stay within budget.
            </p>
        </div>
    );
}
