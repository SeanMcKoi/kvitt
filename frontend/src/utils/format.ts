const LOCALE = "no-NO";
export const DATE_LOCALE = "en-GB";

const compactNumber = new Intl.NumberFormat(LOCALE, {
    notation: "compact",
    maximumFractionDigits: 1,
});

export function formatAmount(
    value: number
) {
    return value.toLocaleString(
        LOCALE,
        {
            minimumFractionDigits: 2,
            maximumFractionDigits: 2,
        }
    );
}

export function formatCompactAmount(
    value: number
) {
    return compactNumber.format(value);
}

export function formatPercent(
    value: number
) {
    return `${value.toLocaleString(
        LOCALE,
        {
            minimumFractionDigits: 1,
            maximumFractionDigits: 1,
        }
    )} %`;
}

export function formatCategory(
    category: string
) {
    return category
        .toLowerCase()
        .split("_")
        .map((word, index) =>
            index > 0 && word === "and"
                ? word
                : word.charAt(0).toUpperCase() + word.slice(1)
        )
        .join(" ");
}

export function formatMonth(
    month: string,
    year: "numeric" | "2-digit" = "numeric"
) {
    const [yearNumber, monthNumber] =
        month.split("-").map(Number);

    return new Date(yearNumber, monthNumber - 1)
        .toLocaleDateString(
            DATE_LOCALE,
            {
                month: "short",
                year,
            }
        );
}

export function formatDate(
    isoDate: string,
    withYear = true
) {
    const [year, month, day] =
        isoDate.split("-").map(Number);

    return new Date(year, month - 1, day)
        .toLocaleDateString(
            DATE_LOCALE,
            {
                day: "numeric",
                month: "short",
                ...(withYear ? { year: "numeric" } : {}),
            }
        );
}

export function formatDateRange(
    from: string,
    to: string
) {
    if (from === to) {
        return formatDate(from);
    }

    const sameYear =
        from.slice(0, 4) === to.slice(0, 4);

    return `${formatDate(from, !sameYear)} – ${formatDate(to)}`;
}
