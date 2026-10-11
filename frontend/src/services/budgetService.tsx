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

export async function getBudget(
    userId: number,
    token: string
): Promise<Budget | null> {

    const response = await fetch(
        `${API_URL}/budget/${userId}`,
{
    headers: {
        Authorization: `Bearer ${token}`,
    },
}
);

if (response.status === 404) {
    return null;
}

if (!response.ok) {
    throw new Error(
        "Failed to fetch budget"
    );
}

return response.json();
}

export async function saveBudget(
    userId: number,
    amount: number,
    token: string
): Promise<Budget> {

    const response = await fetch(
        `${API_URL}/budget/${userId}`,
        {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                Authorization: `Bearer ${token}`,
            },
            body: JSON.stringify({
                amount: amount,
            }),
        }
    );

    if (!response.ok) {
        throw new Error(
            "Failed to save budget"
        );
    }

    return response.json();
}

export async function getBudgetSummary(
    userId: number,
    token: string
): Promise<BudgetSummary | null> {

    const response = await fetch(
        `${API_URL}/budget/${userId}/summary`,
        {
            headers: {
                Authorization: `Bearer ${token}`,
            },
        }
    );

    if (response.status === 404) {
        return null;
    }

    if (!response.ok) {
        throw new Error(
            "Failed to fetch budget summary"
        );
    }

    return response.json();
}

export async function getFixedExpenses(
    userId: number,
    token: string
): Promise<FixedExpense[]> {

    const response = await fetch(
        `${API_URL}/budget/${userId}/fixed-expenses`,
        {
            headers: {
                Authorization: `Bearer ${token}`,
            },
        }
    );

    if (!response.ok) {
        throw new Error(
            "Failed to fetch fixed expenses"
        );
    }

    return response.json();
}

export async function addFixedExpense(
    userId: number,
    amount: number,
    category: string,
    token: string
): Promise<FixedExpense> {

    const response = await fetch(
        `${API_URL}/budget/${userId}/fixed-expenses`,
        {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                Authorization: `Bearer ${token}`,
            },
            body: JSON.stringify({
                amount,
                category,
            }),
        }
    );

    if (!response.ok) {
        throw new Error(
            "Failed to add fixed expense"
        );
    }

    return response.json();
}

export async function deleteFixedExpense(
    userId: number,
    expenseId: number,
    token: string
): Promise<void> {

    const response = await fetch(
        `${API_URL}/budget/${userId}/fixed-expenses/${expenseId}`,
        {
            method: "DELETE",
            headers: {
                Authorization: `Bearer ${token}`,
            },
        }
    );

    if (!response.ok) {
        throw new Error(
            "Failed to delete fixed expense"
        );
    }
}

export async function getBudgetHistory(
    userId: number,
    token: string
): Promise<BudgetHistory[]> {

    const response = await fetch(
        `${API_URL}/budget/${userId}/history`,
        {
            headers: {
                Authorization: `Bearer ${token}`,
            },
        }
    );

    if (!response.ok) {
        throw new Error(
            "Failed to fetch budget history"
        );
    }

    return response.json();
}