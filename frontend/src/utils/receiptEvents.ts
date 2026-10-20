import type { Receipt } from "../types/receipt";

/*
 * In-app events that cross component boundaries: the upload form lives on the
 * dashboard, but the notification bell and the review modal live in the layout,
 * and the receipt lists on the pages need to hear about receipts saved from it.
 */

const SCAN_SUBMITTED = "kvitt:scan-submitted";
const RECEIPT_CREATED = "kvitt:receipt-created";

const receiptEvents = new EventTarget();

function subscribe<T>(
    type: string,
    listener: (detail: T) => void
): () => void {
    const handler = (event: Event) =>
        listener((event as CustomEvent<T>).detail);

    receiptEvents.addEventListener(type, handler);

    return () =>
        receiptEvents.removeEventListener(type, handler);
}

export function emitScanSubmitted(scanId: string) {
    receiptEvents.dispatchEvent(
        new CustomEvent(SCAN_SUBMITTED, { detail: scanId })
    );
}

export function onScanSubmitted(
    listener: (scanId: string) => void
): () => void {
    return subscribe(SCAN_SUBMITTED, listener);
}

export function emitReceiptCreated(receipt: Receipt) {
    receiptEvents.dispatchEvent(
        new CustomEvent(RECEIPT_CREATED, { detail: receipt })
    );
}

export function onReceiptCreated(
    listener: (receipt: Receipt) => void
): () => void {
    return subscribe(RECEIPT_CREATED, listener);
}
