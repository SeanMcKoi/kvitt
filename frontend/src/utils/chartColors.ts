export const CATEGORY_COLORS = [
    "#2a78d6",
    "#eb6834",
    "#1baf7a",
    "#eda100",
    "#e87ba4",
    "#008300",
    "#6250d6",
    "#e34948",
];

export const OTHER_COLOR = "#d6d3d1";

export const UNCATEGORIZED = "Uncategorized";
export const UNCATEGORIZED_COLOR = "#9ca3af";

export const OTHER_LABEL = "Other";

export const CHART_SURFACE = "#f9fafb";
export const CHART_GRID = "#e5e7eb";
export const CHART_MUTED_TEXT = "#6b7280";

export function categoryColorMap(
    categoriesBySpend: string[]
) {
    const colors = new Map(
        categoriesBySpend
            .filter((category) => category !== UNCATEGORIZED)
            .slice(0, CATEGORY_COLORS.length)
            .map((category, index) => [category, CATEGORY_COLORS[index]])
    );

    if (categoriesBySpend.includes(UNCATEGORIZED)) {
        colors.set(UNCATEGORIZED, UNCATEGORIZED_COLOR);
    }

    return colors;
}
