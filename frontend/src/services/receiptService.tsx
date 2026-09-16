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
        `${API_URL}/receipts`,
        {
            headers: {
                Authorization: `Bearer ${token}`,
                "X-User-Id": userId.toString(),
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

    const response = await fetch(
        `${API_URL}/receipts/ocr`,
        {
            method: "POST",
            headers: {
                Authorization: `Bearer ${token}`,
                "X-User-Id": userId.toString(),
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
    userId: number,
    token: string
): Promise<Receipt> {
    const response = await fetch(
        `${API_URL}/receipts`,
        {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                Authorization: `Bearer ${token}`,
                "X-User-Id": userId.toString(),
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
    userId: number,
    token: string
): Promise<void> {
    const response = await fetch(
        `${API_URL}/receipts/${receiptId}`,
        {
            method: "DELETE",
            headers: {
                Authorization: `Bearer ${token}`,
                "X-User-Id": userId.toString(),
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