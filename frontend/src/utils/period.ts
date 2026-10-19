export type PeriodPreset =
    | "month"
    | "last-month"
    | "3m"
    | "12m"
    | "ytd"
    | "all"
    | "custom";

export const DEFAULT_PERIOD: PeriodPreset = "12m";

export const PERIOD_PRESETS: { value: PeriodPreset; label: string }[] = [
    { value: "month", label: "This month" },
    { value: "last-month", label: "Last month" },
    { value: "3m", label: "3 months" },
    { value: "12m", label: "12 months" },
    { value: "ytd", label: "Year to date" },
    { value: "all", label: "All time" },
    { value: "custom", label: "Custom" },
];

export interface DateRange {
    from: string;
    to: string;
}

export interface ResolvedPeriod {
    range: DateRange | null;
    previous: DateRange | null;
}

export function parsePreset(
    value: string | null
): PeriodPreset {
    return PERIOD_PRESETS.some((preset) => preset.value === value)
        ? value as PeriodPreset
        : DEFAULT_PERIOD;
}

export function toIsoDate(
    date: Date
) {
    const month = String(date.getMonth() + 1).padStart(2, "0");
    const day = String(date.getDate()).padStart(2, "0");

    return `${date.getFullYear()}-${month}-${day}`;
}

export function parseIsoDate(
    isoDate: string
) {
    const [year, month, day] = isoDate.split("-").map(Number);

    return new Date(year, month - 1, day);
}

export function isValidIsoDate(
    value: string | null | undefined
): value is string {
    return !!value
        && /^\d{4}-\d{2}-\d{2}$/.test(value)
        && toIsoDate(parseIsoDate(value)) === value;
}

function startOfMonth(
    date: Date
) {
    return new Date(date.getFullYear(), date.getMonth(), 1);
}

function endOfMonth(
    date: Date
) {
    return new Date(date.getFullYear(), date.getMonth() + 1, 0);
}

function addMonths(
    date: Date,
    months: number
) {
    const target = new Date(date.getFullYear(), date.getMonth() + months, 1);

    target.setDate(Math.min(date.getDate(), endOfMonth(target).getDate()));

    return target;
}

function isEndOfMonth(
    date: Date
) {
    return date.getDate() === endOfMonth(date).getDate();
}

function shiftMonths(
    range: DateRange,
    months: number
): DateRange {
    const from = parseIsoDate(range.from);
    const to = parseIsoDate(range.to);

    return {
        from: toIsoDate(addMonths(from, -months)),
        to: toIsoDate(
            isEndOfMonth(to)
                ? endOfMonth(addMonths(startOfMonth(to), -months))
                : addMonths(to, -months)
        ),
    };
}

function precedingRange(
    range: DateRange
): DateRange {
    const from = parseIsoDate(range.from);
    const to = parseIsoDate(range.to);
    const days = Math.round((to.getTime() - from.getTime()) / 86_400_000);

    const previousTo = new Date(from);
    previousTo.setDate(previousTo.getDate() - 1);

    const previousFrom = new Date(previousTo);
    previousFrom.setDate(previousFrom.getDate() - days);

    return {
        from: toIsoDate(previousFrom),
        to: toIsoDate(previousTo),
    };
}

function monthsBack(
    today: Date,
    months: number
): DateRange {
    return {
        from: toIsoDate(startOfMonth(addMonths(today, -months))),
        to: toIsoDate(today),
    };
}

export function resolvePeriod(
    preset: PeriodPreset,
    custom: { from?: string | null; to?: string | null },
    today = new Date()
): ResolvedPeriod {

    switch (preset) {
        case "month": {
            const range = monthsBack(today, 0);
            return { range, previous: shiftMonths(range, 1) };
        }

        case "last-month": {
            const start = startOfMonth(addMonths(today, -1));
            const range = { from: toIsoDate(start), to: toIsoDate(endOfMonth(start)) };
            return { range, previous: shiftMonths(range, 1) };
        }

        case "3m": {
            const range = monthsBack(today, 2);
            return { range, previous: shiftMonths(range, 3) };
        }

        case "12m": {
            const range = monthsBack(today, 11);
            return { range, previous: shiftMonths(range, 12) };
        }

        case "ytd": {
            const range = {
                from: toIsoDate(new Date(today.getFullYear(), 0, 1)),
                to: toIsoDate(today),
            };
            return { range, previous: shiftMonths(range, 12) };
        }

        case "custom": {
            if (
                isValidIsoDate(custom.from)
                && isValidIsoDate(custom.to)
                && custom.from <= custom.to
            ) {
                const range = { from: custom.from, to: custom.to };
                return { range, previous: precedingRange(range) };
            }

            return { range: null, previous: null };
        }

        case "all":
            return { range: null, previous: null };
    }
}

export function chartRange(
    range: DateRange | null
): DateRange | null {
    if (!range) {
        return null;
    }

    const contextStart =
        toIsoDate(startOfMonth(addMonths(parseIsoDate(range.to), -11)));

    return {
        from: range.from < contextStart ? range.from : contextStart,
        to: range.to,
    };
}

export function monthKeysBetween(
    fromMonth: string,
    toMonth: string
) {
    const keys: string[] = [];
    const cursor = parseIsoDate(`${fromMonth}-01`);
    const end = parseIsoDate(`${toMonth}-01`);

    while (cursor <= end) {
        keys.push(toIsoDate(cursor).slice(0, 7));
        cursor.setMonth(cursor.getMonth() + 1);
    }

    return keys;
}
