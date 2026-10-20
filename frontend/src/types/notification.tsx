export type NotificationType =
    | "RECEIPT_READY"
    | "RECEIPT_SCAN_FAILED";

export interface AppNotification {
    id: number;
    type: NotificationType;
    title: string;
    message: string | null;
    // The receipt scan this notification is about (load it with getScan)
    scanId: string | null;
    read: boolean;
    createdAt: string;
}
