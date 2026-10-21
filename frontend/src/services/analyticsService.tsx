const API_URL = "http://localhost:8080/api";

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

async function getAnalytics<T>(path: string, token: string): Promise<T> {
  const response = await fetch(`${API_URL}/analytics${path}`, {
    headers: {
      Authorization: `Bearer ${token}`,
    },
  });

  if (!response.ok) {
    throw new Error(`Failed to fetch analytics: ${response.status}`);
  }

  return response.json();
}

export function getSpendingSummary(
  token: string,
): Promise<SpendingSummary> {
  return getAnalytics(`/me/summary`, token);
}

export function getSpendingByCategory(
  token: string,
): Promise<CategorySpent[]> {
  return getAnalytics(`/me/by-category`, token);
}

export function getSpendingByStore(
  token: string,
): Promise<StoreSpent[]> {
  return getAnalytics(`/me/by-store`, token);
}

export function getSpendingByMonth(
  token: string,
): Promise<MonthlySpent[]> {
  return getAnalytics(`/me/by-month`, token);
}
