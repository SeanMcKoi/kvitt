import type { Receipt } from "../types/receipt";
import type { ReceiptScan, ScanStatus } from "../types/scan";

const API_URL = "http://localhost:8080/api";

interface CreateReceiptItem {
    name: string;
    quantity: number;
    price: number;
}

interface ReceiptData {
    storeName: string;
    receiptDate: string | null;
    location?: string | null;
    totalAmount: number;
    items: CreateReceiptItem[];
}

export async function getReceipts(
    userId: number,
    token: string
): Promise<Receipt[]> {
    const response = await fetch(`${API_URL}/receipts`, {
        headers: {
            Authorization: `Bearer ${token}`,
            "X-User-Id": userId.toString(),
        },
    });

    if (!response.ok) {
        const errorText = await response.text();

        throw new Error(
            `Failed to fetch receipts: ${response.status} ${errorText}`
        );
    }

    return response.json();
}

export async function getMerchants(
    userId: number,
    token: string
): Promise<string[]> {
    const response = await fetch(`${API_URL}/receipts/merchants`, {
        headers: {
            Authorization: `Bearer ${token}`,
            "X-User-Id": userId.toString(),
        },
    });

    if (!response.ok) {
        const errorText = await response.text();

        throw new Error(
            `Failed to fetch merchants: ${response.status} ${errorText}`
        );
    }

    return response.json();
}

/**
 * Uploads a receipt image for background scanning. Returns as soon as the
 * image is stored; a notification arrives when the receipt is ready to verify.
 */
export async function scanReceipt(
    file: File,
    userId: number,
    token: string
): Promise<ReceiptScan> {
    const formData = new FormData();

    formData.append("file", file);

    const response = await fetch(`${API_URL}/receipts/scan`, {
        method: "POST",
        headers: {
            Authorization: `Bearer ${token}`,
            "X-User-Id": userId.toString(),
        },
        body: formData,
    });

    if (!response.ok) {
        const errorText = await response.text();

        throw new Error(
            `Failed to upload receipt: ${response.status} ${errorText}`
        );
    }

    return response.json();
}

export async function getScans(
    statuses: ScanStatus[],
    userId: number,
    token: string
): Promise<ReceiptScan[]> {
    const query = statuses
        .map((status) => `status=${status}`)
        .join("&");

    const response = await fetch(`${API_URL}/receipts/scans?${query}`, {
        headers: {
            Authorization: `Bearer ${token}`,
            "X-User-Id": userId.toString(),
        },
    });

    if (!response.ok) {
        const errorText = await response.text();

        throw new Error(
            `Failed to fetch scans: ${response.status} ${errorText}`
        );
    }

    return response.json();
}

export async function getScan(
    scanId: string,
    userId: number,
    token: string
): Promise<ReceiptScan> {
    const response = await fetch(`${API_URL}/receipts/scans/${scanId}`, {
        headers: {
            Authorization: `Bearer ${token}`,
            "X-User-Id": userId.toString(),
        },
    });

    if (!response.ok) {
        const errorText = await response.text();

        throw new Error(
            `Failed to fetch scan: ${response.status} ${errorText}`
        );
    }

    return response.json();
}

/**
 * Saves a verified scan as a receipt. Safe to call twice: the second call
 * returns the receipt from the first (created: false) instead of a duplicate.
 */
export async function submitScan(
    scanId: string,
    receipt: ReceiptData,
    userId: number,
    token: string
): Promise<{ receipt: Receipt; created: boolean }> {
    const response = await fetch(
        `${API_URL}/receipts/scans/${scanId}/submit`,
        {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                Authorization: `Bearer ${token}`,
                "X-User-Id": userId.toString(),
            },
            body: JSON.stringify({
                storeName: receipt.storeName,
                receiptDate: receipt.receiptDate,
                location: receipt.location,
                totalAmount: receipt.totalAmount,
                items: receipt.items,
            }),
        }
    );

    if (!response.ok) {
        const errorText = await response.text();

        throw new Error(
            `Failed to save receipt: ${response.status} ${errorText}`
        );
    }

    return {
        receipt: await response.json(),
        created: response.status === 201,
    };
}

export async function retryScan(
    scanId: string,
    userId: number,
    token: string
): Promise<ReceiptScan> {
    const response = await fetch(
        `${API_URL}/receipts/scans/${scanId}/retry`,
        {
            method: "POST",
            headers: {
                Authorization: `Bearer ${token}`,
                "X-User-Id": userId.toString(),
            },
        }
    );

    if (!response.ok) {
        const errorText = await response.text();

        throw new Error(
            `Failed to retry scan: ${response.status} ${errorText}`
        );
    }

    return response.json();
}

export async function discardScan(
    scanId: string,
    userId: number,
    token: string
): Promise<void> {
    const response = await fetch(`${API_URL}/receipts/scans/${scanId}`, {
        method: "DELETE",
        headers: {
            Authorization: `Bearer ${token}`,
            "X-User-Id": userId.toString(),
        },
    });

    if (!response.ok) {
        const errorText = await response.text();

        throw new Error(
            `Failed to discard scan: ${response.status} ${errorText}`
        );
    }
}

export async function createReceipt(
    storeName: string,
    totalAmount: number,
    items: CreateReceiptItem[],
    userId: number,
    token: string,
    receiptDate?: string | null,
    location?: string | null
): Promise<Receipt> {
    const response = await fetch(`${API_URL}/receipts`, {
        method: "POST",
        headers: {
            "Content-Type": "application/json",
            Authorization: `Bearer ${token}`,
            "X-User-Id": userId.toString(),
        },
        body: JSON.stringify({
            storeName,
            receiptDate:
                receiptDate ??
                new Date().toISOString().split("T")[0],
            location,
            totalAmount,
            items,
        }),
    });

    if (!response.ok) {
        const errorText = await response.text();

        throw new Error(
            `Failed to create receipt: ${response.status} ${errorText}`
        );
    }

    return response.json();
}

export async function updateReceipt(
    receiptId: number,
    receipt: ReceiptData,
    userId: number,
    token: string
): Promise<Receipt> {
    const response = await fetch(`${API_URL}/receipts/${receiptId}`, {
        method: "PUT",
        headers: {
            "Content-Type": "application/json",
            Authorization: `Bearer ${token}`,
            "X-User-Id": userId.toString(),
        },
        body: JSON.stringify({
            storeName: receipt.storeName,
            receiptDate: receipt.receiptDate,
            location: receipt.location,
            totalAmount: receipt.totalAmount,
            items: receipt.items,
        }),
    });

    if (!response.ok) {
        const errorText = await response.text();

        throw new Error(
            `Failed to update receipt: ${response.status} ${errorText}`
        );
    }

    return response.json();
}

export async function deleteReceipt(
    receiptId: number,
    userId: number,
    token: string
): Promise<void> {
    const response = await fetch(`${API_URL}/receipts/${receiptId}`, {
        method: "DELETE",
        headers: {
            Authorization: `Bearer ${token}`,
            "X-User-Id": userId.toString(),
        },
    });

    if (!response.ok) {
        const errorText = await response.text();

        throw new Error(
            `Failed to delete receipt: ${response.status} ${errorText}`
        );
    }
}