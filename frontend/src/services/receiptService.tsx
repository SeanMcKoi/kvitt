import type { Receipt } from "../types/receipt";

const API_URL = "http://localhost:8080/api";

interface CreateReceiptItem {
    name: string;
    quantity: number;
    price: number;
}

export async function getReceipts(
    userId: number,
    token: string
): Promise<Receipt[]> {
    const response = await fetch(
        `${API_URL}/users/${userId}/receipts`,
        {
            headers: {
                Authorization: `Bearer ${token}`,
            },
        }
    );

    if (!response.ok) {
        const errorText = await response.text();

        throw new Error(
            `Failed to fetch receipts: ${response.status} ${errorText}`
        );
    }

    return response.json();
}

export async function uploadReceipt(
    file: File,
    userId: number,
    token: string
): Promise<Receipt> {
    const formData = new FormData();

    formData.append("image", file);
    formData.append(
        "userId",
        userId.toString()
    );

    const response = await fetch(
        `${API_URL}/receipts/ocr`,
        {
            method: "POST",
            headers: {
                Authorization: `Bearer ${token}`,
            },
            body: formData,
        }
    );

    if (!response.ok) {
        const errorText = await response.text();

        throw new Error(
            `Failed to process receipt: ${response.status} ${errorText}`
        );
    }

    return response.json();
}

export async function createReceipt(
    storeName: string,
    totalAmount: number,
    items: CreateReceiptItem[],
    token: string
): Promise<Receipt> {
    const response = await fetch(
        `${API_URL}/receipts`,
        {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                Authorization: `Bearer ${token}`,
            },
            body: JSON.stringify({
                storeName,
                receiptDate: new Date()
                    .toISOString()
                    .split("T")[0],
                totalAmount,
                items,
            }),
        }
    );

    if (!response.ok) {
        const errorText = await response.text();

        throw new Error(
            `Failed to create receipt: ${response.status} ${errorText}`
        );
    }

    return response.json();
}

export async function deleteReceipt(
    receiptId: number,
    token: string
): Promise<void> {
    const response = await fetch(
        `${API_URL}/receipts/${receiptId}`,
        {
            method: "DELETE",
            headers: {
                Authorization: `Bearer ${token}`,
            },
        }
    );

    if (!response.ok) {
        const errorText = await response.text();

        throw new Error(
            `Failed to delete receipt: ${response.status} ${errorText}`
        );
    }
}