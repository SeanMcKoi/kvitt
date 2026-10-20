export type ScanStatus =
    | "QUEUED"
    | "PROCESSING"
    | "READY_FOR_REVIEW"
    | "FAILED"
    | "SUBMITTED"
    | "DISCARDED";

export interface ScanDraftItem {
    name: string;
    quantity: number;
    price: number;
    category: string | null;
}

export interface ScanDraft {
    storeName: string | null;
    location: string | null;
    receiptDate: string | null;
    totalAmount: number | null;
    items: ScanDraftItem[];
}

export interface ReceiptScan {
    scanId: string;
    status: ScanStatus;
    fileName: string | null;
    errorMessage: string | null;
    receiptId: number | null;
    createdAt: string;
    // Null until OCR has finished
    draft: ScanDraft | null;
}
