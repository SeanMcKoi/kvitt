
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
            ...(options.body
                ? { "Content-Type": "application/json" }
                : {}),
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

export async function getBudget(
    userId: number,
    token: string,
): Promise<Budget | null> {
    const response = await fetch(`${API_URL}/budget/${userId}`, {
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
    userId: number,
    amount: number,
    token: string,
): Promise<Budget> {
    return request<Budget>(`/budget/${userId}`, token, {
        method: "POST",
        body: JSON.stringify({ amount }),
    });
}

export async function getBudgetSummary(
    userId: number,
    token: string,
): Promise<BudgetSummary | null> {
    const response = await fetch(
        `${API_URL}/budget/${userId}/summary`,
        {
            headers: {
                Authorization: `Bearer ${token}`,
            },
        },
    );

    if (response.status === 404) {
        return null;
    }

    if (!response.ok) {
        throw new Error("Failed to fetch budget summary");
    }

    return response.json();
}

export async function getFixedExpenses(
    userId: number,
    token: string,
): Promise<FixedExpense[]> {
    return request<FixedExpense[]>(
        `/budget/${userId}/fixed-expenses`,
        token,
    );
}

export async function addFixedExpense(
    userId: number,
    amount: number,
    category: string,
    token: string,
): Promise<FixedExpense> {
    return request<FixedExpense>(
        `/budget/${userId}/fixed-expenses`,
        token,
        {
            method: "POST",
            body: JSON.stringify({ amount, category }),
        },
    );
}

export async function deleteFixedExpense(
    userId: number,
    expenseId: number,
    token: string,
): Promise<void> {
    await request<void>(
        `/budget/${userId}/fixed-expenses/${expenseId}`,
        token,
        { method: "DELETE" },
    );
}

export async function getBudgetHistory(
    userId: number,
    token: string,
): Promise<BudgetHistory[]> {
    return request<BudgetHistory[]>(
        `/budget/${userId}/history`,
        token,
    );
}

export async function getSubBudgets(
    userId: number,
    token: string,
): Promise<SubBudget[]> {
    return request<SubBudget[]>(
        `/budget/${userId}/sub-budgets`,
        token,
    );
}

export async function getSubBudgetUsage(
    userId: number,
    token: string,
): Promise<Record<string, number>> {
    return request<Record<string, number>>(
        `/budget/${userId}/sub-budget-usage`,
        token,
    );
}

export async function createSubBudget(
    userId: number,
    name: string,
    amount: number,
    token: string,
    color: string = "#6366F1",
): Promise<SubBudget> {
    return request<SubBudget>(
        `/budget/${userId}/sub-budgets`,
        token,
        {
            method: "POST",
            body: JSON.stringify({ name, amount, color }),
        },
    );
}

export async function updateSubBudget(
    userId: number,
    subBudgetId: number,
    name: string,
    amount: number,
    token: string,
    color: string = "#6366F1",
): Promise<SubBudget> {
    return request<SubBudget>(
        `/budget/${userId}/sub-budgets/${subBudgetId}`,
        token,
        {
            method: "PUT",
            body: JSON.stringify({ name, amount, color }),
        },
    );
}

export async function deleteSubBudget(
    userId: number,
    subBudgetId: number,
    token: string,
): Promise<void> {
    await request<void>(
        `/budget/${userId}/sub-budgets/${subBudgetId}`,
        token,
        { method: "DELETE" },
    );
}

export async function getMerchantMappings(
    userId: number,
    token: string,
): Promise<MerchantBudgetMapping[]> {
    return request<MerchantBudgetMapping[]>(
        `/budget/${userId}/merchant-mappings`,
        token,
    );
}

export async function saveMerchantMapping(
    userId: number,
    storeName: string,
    subBudgetId: number,
    token: string,
): Promise<MerchantBudgetMapping> {
    return request<MerchantBudgetMapping>(
        `/budget/${userId}/merchant-mappings`,
        token,
        {
            method: "PUT",
            body: JSON.stringify({ storeName, subBudgetId }),
        },
    );
}

export async function deleteMerchantMapping(
    userId: number,
    storeName: string,
    token: string,
): Promise<void> {
    await request<void>(
        `/budget/${userId}/merchant-mappings?storeName=${encodeURIComponent(storeName)}`,
        token,
        { method: "DELETE" },
    );
}
