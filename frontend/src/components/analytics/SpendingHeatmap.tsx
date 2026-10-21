import { useEffect, useRef, useState } from "react";

import type { DailySpent, StoreSpent } from "../../services/analyticsService";
import { DATE_LOCALE, formatAmount, formatDate, formatPercent } from "../../utils/format";
import { parseIsoDate, toIsoDate } from "../../utils/period";
import type { DateRange } from "../../utils/period";

interface SpendingHeatmapProps {
    days: DailySpent[];
    range: DateRange | null;
    today: string;
    loadDayStores: (date: string) => Promise<StoreSpent[]>;
    onShowDay: (date: string) => void;
}

interface DayDetails {
    date: string;
    stores: StoreSpent[] | null;
    error: boolean;
}

const WEEKDAYS = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"];
const WEEKDAY_NAMES = ["Mondays", "Tuesdays", "Wednesdays", "Thursdays", "Fridays", "Saturdays", "Sundays"];

const LEVEL_COLORS = ["#f3f4f6", "#c7d2fe", "#818cf8", "#4f46e5", "#3730a3"];

const MAX_DAYS = 371;
const CELL = 12;
const GAP = 3;

function addDays(
    isoDate: string,
    days: number
) {
    const date = parseIsoDate(isoDate);
    date.setDate(date.getDate() + days);
    return toIsoDate(date);
}

function weekdayIndex(
    isoDate: string
) {
    return (parseIsoDate(isoDate).getDay() + 6) % 7;
}

function levelScale(
    amounts: number[]
) {
    const sorted =
        amounts.filter((amount) => amount > 0).sort((a, b) => a - b);

    const max =
        sorted.at(-1) ?? 0;

    if (sorted.length < 8) {
        return (amount: number) =>
            amount <= 0 ? 0 : Math.max(1, Math.ceil((amount / max) * 4));
    }

    const quantile = (p: number) =>
        sorted[Math.floor(p * (sorted.length - 1))];

    const thresholds =
        [quantile(0.25), quantile(0.5), quantile(0.75)];

    return (amount: number) => {
        if (amount <= 0) {
            return 0;
        }

        const index = thresholds.findIndex((threshold) => amount <= threshold);
        return index === -1 ? 4 : index + 1;
    };
}

export default function SpendingHeatmap({
    days,
    range,
    today,
    loadDayStores,
    onShowDay,
}: SpendingHeatmapProps) {

    const [details, setDetails] =
        useState<DayDetails | null>(null);

    const scrollerRef =
        useRef<HTMLDivElement>(null);

    const byDate =
        new Map(days.map((day) => [day.date, day]));

    const end =
        range?.to ?? today;

    const requestedStart =
        range?.from ?? days[0]?.date ?? addDays(end, -364);

    const earliestStart =
        addDays(end, -(MAX_DAYS - 1));

    const start =
        requestedStart > earliestStart ? requestedStart : earliestStart;

    const isTruncated =
        requestedStart < start;

    const gridStart =
        addDays(start, -weekdayIndex(start));

    const weeks: string[][] = [];

    for (let date = gridStart; date <= end || weeks.at(-1)?.length !== 7;) {
        if (!weeks.length || weeks.at(-1)!.length === 7) {
            weeks.push([]);
        }

        weeks.at(-1)!.push(date);
        date = addDays(date, 1);
    }

    const spanDays =
        days.filter((day) => day.date >= start && day.date <= end);

    const levelOf =
        levelScale(spanDays.map((day) => day.totalSpent));

    useEffect(() => {
        const scroller = scrollerRef.current;

        if (scroller) {
            scroller.scrollLeft = scroller.scrollWidth;
        }
    }, [start, end]);

    function handleSelectDay(
        date: string
    ) {
        if (details?.date === date) {
            setDetails(null);
            return;
        }

        setDetails({ date, stores: null, error: false });

        loadDayStores(date)
            .then((stores) => {
                setDetails((current) =>
                    current?.date === date ? { date, stores, error: false } : current
                );
            })
            .catch(() => {
                setDetails((current) =>
                    current?.date === date ? { date, stores: null, error: true } : current
                );
            });
    }

    const selectedDay =
        details ? byDate.get(details.date) : undefined;

    return (
        <section className="mt-8 max-w-5xl rounded-2xl border border-gray-200 p-6">
            <div className="flex flex-wrap items-baseline justify-between gap-2">
                <h2 className="text-lg font-semibold text-gray-900">
                    Spending calendar
                </h2>

                {isTruncated && (
                    <p className="text-xs text-gray-500">
                        Showing the last 12 months of the period
                    </p>
                )}
            </div>

            <div className="mt-4 grid gap-8">
                <div className="min-w-0">
                    <div className="flex gap-2">
                        <div
                            aria-hidden
                            className="flex shrink-0 flex-col text-[10px] leading-none text-gray-500"
                            style={{ gap: GAP, paddingTop: 16 }}
                        >
                            {WEEKDAYS.map((weekday, index) => (
                                <span
                                    key={weekday}
                                    className="flex items-center"
                                    style={{ height: CELL }}
                                >
                                    {index % 2 === 0 ? weekday : ""}
                                </span>
                            ))}
                        </div>

                        <div
                            ref={scrollerRef}
                            className="overflow-x-auto pb-1"
                        >
                            <div
                                className="flex"
                                style={{ gap: GAP }}
                            >
                                {weeks.map((week, weekIndex) => {
                                    const monthStart =
                                        week.find((date) => date.endsWith("-01") && date >= start && date <= end);

                                    const label =
                                        monthStart ?? (weekIndex === 0 ? start : null);

                                    return (
                                        <div
                                            key={week[0]}
                                            className="flex flex-col"
                                            style={{ gap: GAP }}
                                        >
                                            <span
                                                aria-hidden
                                                className="h-[13px] text-[10px] leading-none whitespace-nowrap text-gray-500"
                                                style={{ width: CELL }}
                                            >
                                                {label
                                                    ? parseIsoDate(label).toLocaleDateString(DATE_LOCALE, { month: "short" })
                                                    : ""}
                                            </span>

                                            {week.map((date) => {
                                                const isInRange =
                                                    date >= start && date <= end;

                                                const day =
                                                    byDate.get(date);

                                                if (!isInRange) {
                                                    return (
                                                        <span
                                                            key={date}
                                                            style={{ width: CELL, height: CELL }}
                                                        />
                                                    );
                                                }

                                                if (!day) {
                                                    return (
                                                        <span
                                                            key={date}
                                                            title={`${formatDate(date)}: nothing spent`}
                                                            className="rounded-[3px]"
                                                            style={{ width: CELL, height: CELL, backgroundColor: LEVEL_COLORS[0] }}
                                                        />
                                                    );
                                                }

                                                const isSelected =
                                                    details?.date === date;

                                                const description =
                                                    `${formatDate(date)}: ${formatAmount(day.totalSpent)} kr, ${day.receiptCount} ${day.receiptCount === 1 ? "receipt" : "receipts"}`;

                                                return (
                                                    <button
                                                        key={date}
                                                        type="button"
                                                        title={description}
                                                        aria-label={description}
                                                        aria-pressed={isSelected}
                                                        onClick={() => handleSelectDay(date)}
                                                        className={`rounded-[3px] transition-transform hover:scale-125 focus-visible:outline-2 focus-visible:outline-offset-1 focus-visible:outline-indigo-500 ${
                                                            isSelected ? "ring-2 ring-gray-900 ring-offset-1" : ""
                                                        }`}
                                                        style={{
                                                            width: CELL,
                                                            height: CELL,
                                                            backgroundColor: LEVEL_COLORS[levelOf(day.totalSpent)],
                                                        }}
                                                    />
                                                );
                                            })}
                                        </div>
                                    );
                                })}
                            </div>
                        </div>
                    </div>

                    <div className="mt-3 flex items-center justify-end gap-1 text-[10px] text-gray-500">
                        Less
                        {LEVEL_COLORS.map((color) => (
                            <span
                                key={color}
                                aria-hidden
                                className="size-2.5 rounded-[2px]"
                                style={{ backgroundColor: color }}
                            />
                        ))}
                        More
                    </div>

                    {details && (
                        <DayPanel
                            details={details}
                            day={selectedDay}
                            onShowDay={() => onShowDay(details.date)}
                            onClose={() => setDetails(null)}
                        />
                    )}
                </div>

                <WeekdayBreakdown days={days} />
            </div>
        </section>
    );
}

function DayPanel({
    details,
    day,
    onShowDay,
    onClose,
}: {
    details: DayDetails;
    day: DailySpent | undefined;
    onShowDay: () => void;
    onClose: () => void;
}) {
    return (
        <div className="mt-4 rounded-xl bg-gray-50 p-4 text-sm">
            <div className="flex items-start justify-between gap-4">
                <div>
                    <p className="font-semibold text-gray-900">
                        {parseIsoDate(details.date).toLocaleDateString(DATE_LOCALE, {
                            weekday: "long",
                            day: "numeric",
                            month: "long",
                            year: "numeric",
                        })}
                    </p>

                    {day && (
                        <p className="text-gray-500">
                            {formatAmount(day.totalSpent)} kr · {day.receiptCount} {day.receiptCount === 1 ? "receipt" : "receipts"}
                        </p>
                    )}
                </div>

                <button
                    type="button"
                    onClick={onClose}
                    aria-label="Close day details"
                    className="flex size-7 items-center justify-center rounded-full text-gray-500 hover:bg-gray-200 hover:text-gray-900"
                >
                    ×
                </button>
            </div>

            {details.error ? (
                <p className="mt-3 text-red-600">
                    Could not load this day.
                </p>
            ) : details.stores === null ? (
                <p className="mt-3 text-gray-500">
                    Loading…
                </p>
            ) : (
                <ul className="mt-3 space-y-1">
                    {details.stores.map((store) => (
                        <li
                            key={store.storeName ?? ""}
                            className="flex justify-between gap-4"
                        >
                            <span className="text-gray-700">
                                {store.storeName || "Unknown store"}
                                {store.receiptCount > 1 && (
                                    <span className="text-gray-500"> ×{store.receiptCount}</span>
                                )}
                            </span>

                            <span className="text-gray-900 tabular-nums">
                                {formatAmount(store.totalSpent)} kr
                            </span>
                        </li>
                    ))}
                </ul>
            )}

            <button
                type="button"
                onClick={onShowDay}
                className="mt-3 font-medium text-indigo-700 hover:text-indigo-900"
            >
                Show only this day →
            </button>
        </div>
    );
}

function WeekdayBreakdown({
    days,
}: {
    days: DailySpent[];
}) {
    const totals =
        WEEKDAYS.map(() => 0);

    for (const day of days) {
        totals[weekdayIndex(day.date)] += day.totalSpent;
    }

    const total =
        totals.reduce((sum, value) => sum + value, 0);

    const max =
        Math.max(...totals);

    const busiest =
        totals.indexOf(max);

    const showHeadline =
        days.length >= 5 && total > 0;

    return (
        <div className="max-w-md">
            <h3 className="text-sm font-semibold text-gray-900">
                By weekday
            </h3>

            {showHeadline && (
                <p className="mt-1 text-sm text-gray-500">
                    You spend the most on {WEEKDAY_NAMES[busiest]} ({formatPercent((max / total) * 100)}).
                </p>
            )}

            <ul className="mt-3 space-y-2">
                {WEEKDAYS.map((weekday, index) => (
                    <li
                        key={weekday}
                        className="grid grid-cols-[2.5rem_minmax(0,1fr)_auto] items-center gap-3 text-xs"
                    >
                        <span className="text-gray-600">
                            {weekday}
                        </span>

                        <span className="h-2 rounded-full bg-gray-100">
                            <span
                                className="block h-2 rounded-full bg-indigo-500"
                                style={{ width: `${max > 0 ? (totals[index] / max) * 100 : 0}%` }}
                            />
                        </span>

                        <span className="text-right text-gray-900 tabular-nums">
                            {formatAmount(totals[index])} kr
                        </span>
                    </li>
                ))}
            </ul>
        </div>
    );
}
