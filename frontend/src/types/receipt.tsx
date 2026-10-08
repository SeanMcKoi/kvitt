export interface ReceiptItem {
    id: number;
    name: string;
    price: number;
    quantity: number;
}

export interface Receipt {
    id: number;
    storeName: string;
    receiptDate: string | null;
    location: string | null;
    totalAmount: number | null;
    items: ReceiptItem[];
}