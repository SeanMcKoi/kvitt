const API_URL = "http://localhost:8080/api";

export interface SpendingSummary {
    receiptCount: number;
    totalSpent: number;
    itemCount: number;
}

export interface CategorySpent {
    category: string;
    totalSpent: number;
    itemCount: number;
}

export interface StoreSpent {
    storeName: string;
    totalSpent: number;
    receiptCount: number;
    lastVisit: string | null;
}

export interface MonthlySpent {
    month: string;
    totalSpent: number;
}

export interface MonthlyCategorySpent {
    month: string;
    category: string;
    totalSpent: number;
}

export interface DailySpent {
    date: string;
    totalSpent: number;
    receiptCount: number;
}

export interface TopItem {
    name: string;
    totalSpent: number;
    purchaseCount: number;
    totalQuantity: number;
    averageUnitPrice: number | null;
    lastUnitPrice: number | null;
    lastPurchased: string | null;
}

export type ItemSort = "spend" | "count";

export interface PricePoint {
    date: string;
    storeName: string | null;
    unitPrice: number;
}

export interface InsightLink {
    category: string | null;
    store: string | null;
    item: string | null;
    from: string | null;
    to: string | null;
}

export interface Insight {
    type: "category-change" | "price-increase" | "new-store" | "uncategorized" | "largest-receipt";
    tone: "positive" | "negative" | "neutral";
    title: string;
    detail: string;
    link: InsightLink;
}

export interface AnalyticsFilter {
    from?: string | null;
    to?: string | null;
    category?: string | null;
    store?: string | null;
}

function toQueryString(
    values: object
) {
    const params = new URLSearchParams();

    for (const [key, value] of Object.entries(values)) {
        if (value !== null && value !== undefined && value !== "") {
            params.set(key, String(value));
        }
    }

    const query = params.toString();

    return query ? `?${query}` : "";
}

async function getAnalytics<T>(
    path: string,
    token: string,
    params: object,
    signal?: AbortSignal
): Promise<T> {

    const response = await fetch(
        `${API_URL}/analytics${path}${toQueryString(params)}`,
        {
            headers: {
                Authorization: `Bearer ${token}`,
            },
            signal,
        }
    );

    if (!response.ok) {
        throw new Error(
            `Failed to fetch analytics: ${response.status}`
        );
    }

    return response.json();
}

export function getSpendingSummary(
    userId: number,
    token: string,
    filter: AnalyticsFilter = {},
    signal?: AbortSignal
): Promise<SpendingSummary> {
    return getAnalytics(
        `/user/${userId}/summary`,
        token,
        filter,
        signal
    );
}

export function getSpendingByCategory(
    userId: number,
    token: string,
    filter: AnalyticsFilter = {},
    signal?: AbortSignal
): Promise<CategorySpent[]> {
    return getAnalytics(
        `/user/${userId}/by-category`,
        token,
        filter,
        signal
    );
}

export function getSpendingByStore(
    userId: number,
    token: string,
    filter: AnalyticsFilter = {},
    signal?: AbortSignal
): Promise<StoreSpent[]> {
    return getAnalytics(
        `/user/${userId}/by-store`,
        token,
        filter,
        signal
    );
}

export function getSpendingByMonth(
    userId: number,
    token: string,
    filter: AnalyticsFilter = {},
    signal?: AbortSignal
): Promise<MonthlySpent[]> {
    return getAnalytics(
        `/user/${userId}/by-month`,
        token,
        filter,
        signal
    );
}

export function getSpendingByMonthAndCategory(
    userId: number,
    token: string,
    filter: AnalyticsFilter = {},
    signal?: AbortSignal
): Promise<MonthlyCategorySpent[]> {
    return getAnalytics(
        `/user/${userId}/by-month-category`,
        token,
        filter,
        signal
    );
}

export function getSpendingByDay(
    userId: number,
    token: string,
    filter: AnalyticsFilter = {},
    signal?: AbortSignal
): Promise<DailySpent[]> {
    return getAnalytics(
        `/user/${userId}/by-day`,
        token,
        filter,
        signal
    );
}

export function getTopItems(
    userId: number,
    token: string,
    filter: AnalyticsFilter = {},
    sort: ItemSort = "spend",
    limit = 10,
    signal?: AbortSignal
): Promise<TopItem[]> {
    return getAnalytics(
        `/user/${userId}/items/top`,
        token,
        { ...filter, sort, limit },
        signal
    );
}

export function getPriceHistory(
    userId: number,
    token: string,
    itemName: string,
    signal?: AbortSignal
): Promise<PricePoint[]> {
    return getAnalytics(
        `/user/${userId}/items/price-history`,
        token,
        { name: itemName },
        signal
    );
}

export function getInsights(
    userId: number,
    token: string,
    filter: AnalyticsFilter = {},
    signal?: AbortSignal
): Promise<Insight[]> {
    return getAnalytics(
        `/user/${userId}/insights`,
        token,
        { from: filter.from, to: filter.to },
        signal
    );
}
