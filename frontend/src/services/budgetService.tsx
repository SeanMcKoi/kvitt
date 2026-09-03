const API_URL = "http://localhost:8080/api/budget";

export interface Budget {
    id: number;
    userId: number;
    amount: number;
}

export interface BudgetSummary {
    budget: number;
    spent: number;
    remaining: number;
    percentageUsed: number;
}

export async function getBudget(
    userId: number,
    token: string
): Promise<Budget | null> {

    const response = await fetch(
        `${API_URL}/${userId}`,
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
        `${API_URL}/${userId}`,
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
        `${API_URL}/${userId}/summary`,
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