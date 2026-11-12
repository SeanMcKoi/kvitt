const API_URL = "http://localhost:8080/api";

export interface Budget {
    id: number;
    userId: number;
    amount: number;
}

export interface BudgetSummary {
    budget: number;
    spent: number;
    fixedExpenses: number;
    remaining: number;
    percentageUsed: number;
}

export interface FixedExpense {
    id: number;
    userId: number;
    amount: number;
    category: string;
}

export interface BudgetHistory {
    id: number;
    userId: number;
    year: number;
    month: number;
    budgetAmount: number;
    spent: number;
    fixedExpenses: number;
    totalUsed: number;
    remaining: number;
}

export interface SubBudget {
    id: number;
    userId: number;
    name: string;
    amount: number;
    color: string;
}

export interface MerchantBudgetMapping {
    id: number;
    userId: number;
    storeName: string;
    subBudgetId: number;
}

async function request<T>(
    url: string,
    token: string,
    options: RequestInit = {},
): Promise<T> {
    const response = await fetch(`${API_URL}${url}`, {
        ...options,
        headers: {
            ...(options.body ? { "Content-Type": "application/json" } : {}),
            Authorization: `Bearer ${token}`,
            ...options.headers,
        },
    });

    if (!response.ok) {
        throw new Error(
            `Request failed: ${response.status} ${response.statusText}`,
        );
    }

    if (response.status === 204) {
        return undefined as T;
    }

    return response.json() as Promise<T>;
}

// Budget

export async function getBudget(
    token: string,
): Promise<Budget | null> {
    const response = await fetch(`${API_URL}/budget/me`, {
        headers: {
            Authorization: `Bearer ${token}`,
        },
    });

    if (response.status === 404) {
        return null;
    }

    if (!response.ok) {
        throw new Error("Failed to fetch budget");
    }

    return response.json();
}

export async function saveBudget(
    amount: number,
    token: string,
): Promise<Budget> {
    return request<Budget>("/budget/me", token, {
        method: "POST",
        body: JSON.stringify({ amount }),
    });
}

export async function getBudgetSummary(
    token: string,
): Promise<BudgetSummary | null> {
    const response = await fetch(`${API_URL}/budget/me/summary`, {
        headers: {
            Authorization: `Bearer ${token}`,
        },
    });

    if (response.status === 404) {
        return null;
    }

    if (!response.ok) {
        throw new Error("Failed to fetch budget summary");
    }

    return response.json();
}

// Fixed expenses

export async function getFixedExpenses(
    token: string,
): Promise<FixedExpense[]> {
    return request<FixedExpense[]>("/budget/me/fixed-expenses", token);
}

export async function addFixedExpense(
    amount: number,
    category: string,
    token: string,
): Promise<FixedExpense> {
    return request<FixedExpense>("/budget/me/fixed-expenses", token, {
        method: "POST",
        body: JSON.stringify({ amount, category }),
    });
}

export async function deleteFixedExpense(
    expenseId: number,
    token: string,
): Promise<void> {
    return request<void>(
        `/budget/me/fixed-expenses/${expenseId}`,
        token,
        { method: "DELETE" },
    );
}

// Budget history

export async function getBudgetHistory(
    token: string,
): Promise<BudgetHistory[]> {
    return request<BudgetHistory[]>("/budget/me/history", token);
}

// Sub-budgets

export async function getSubBudgets(
    token: string,
): Promise<SubBudget[]> {
    return request<SubBudget[]>("/budget/me/sub-budgets", token);
}

export async function getSubBudgetUsage(
    token: string,
): Promise<Record<string, number>> {
    return request<Record<string, number>>(
        "/budget/me/sub-budget-usage",
        token,
    );
}

export async function createSubBudget(
    name: string,
    amount: number,
    token: string,
    color: string = "#6366F1",
): Promise<SubBudget> {
    return request<SubBudget>("/budget/me/sub-budgets", token, {
        method: "POST",
        body: JSON.stringify({ name, amount, color }),
    });
}

export async function updateSubBudget(
    subBudgetId: number,
    name: string,
    amount: number,
    token: string,
    color: string = "#6366F1",
): Promise<SubBudget> {
    return request<SubBudget>(
        `/budget/me/sub-budgets/${subBudgetId}`,
        token,
        {
            method: "PUT",
            body: JSON.stringify({ name, amount, color }),
        },
    );
}

export async function deleteSubBudget(
    subBudgetId: number,
    token: string,
): Promise<void> {
    return request<void>(
        `/budget/me/sub-budgets/${subBudgetId}`,
        token,
        { method: "DELETE" },
    );
}

// Merchant mappings

export async function getMerchantMappings(
    token: string,
): Promise<MerchantBudgetMapping[]> {
    return request<MerchantBudgetMapping[]>(
        "/budget/me/merchant-mappings",
        token,
    );
}

export async function saveMerchantMapping(
    storeName: string,
    subBudgetId: number,
    token: string,
): Promise<MerchantBudgetMapping> {
    return request<MerchantBudgetMapping>(
        "/budget/me/merchant-mappings",
        token,
        {
            method: "PUT",
            body: JSON.stringify({ storeName, subBudgetId }),
        },
    );
}

export async function deleteMerchantMapping(
    storeName: string,
    token: string,
): Promise<void> {
    return request<void>(
        `/budget/me/merchant-mappings?storeName=${encodeURIComponent(storeName)}`,
        token,
        { method: "DELETE" },
    );
}
