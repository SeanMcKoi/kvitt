const API_URL = "http://localhost:8083/api/analytics";

export interface SpendingSummary {
    receiptCount: number;
    totalSpent: number;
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
}

export interface MonthlySpent {
    month: string;
    totalSpent: number;
}

async function getAnalytics<T>(
    path: string,
    token: string
): Promise<T> {

    const response = await fetch(
        `${API_URL}${path}`,
        {
            headers: {
                Authorization: `Bearer ${token}`,
            },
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
    token: string
): Promise<SpendingSummary> {
    return getAnalytics(
        `/user/${userId}/summary`,
        token
    );
}

export function getSpendingByCategory(
    userId: number,
    token: string
): Promise<CategorySpent[]> {
    return getAnalytics(
        `/user/${userId}/by-category`,
        token
    );
}

export function getSpendingByStore(
    userId: number,
    token: string
): Promise<StoreSpent[]> {
    return getAnalytics(
        `/user/${userId}/by-store`,
        token
    );
}

export function getSpendingByMonth(
    userId: number,
    token: string
): Promise<MonthlySpent[]> {
    return getAnalytics(
        `/user/${userId}/by-month`,
        token
    );
}
