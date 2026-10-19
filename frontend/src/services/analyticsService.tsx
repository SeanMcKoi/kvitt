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

export interface AnalyticsFilter {
    from?: string | null;
    to?: string | null;
    category?: string | null;
    store?: string | null;
}

function toQueryString(
    filter: AnalyticsFilter
) {
    const params = new URLSearchParams();

    for (const [key, value] of Object.entries(filter)) {
        if (value) {
            params.set(key, value);
        }
    }

    const query = params.toString();

    return query ? `?${query}` : "";
}

async function getAnalytics<T>(
    path: string,
    token: string,
    filter: AnalyticsFilter,
    signal?: AbortSignal
): Promise<T> {

    const response = await fetch(
        `${API_URL}/analytics${path}${toQueryString(filter)}`,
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
