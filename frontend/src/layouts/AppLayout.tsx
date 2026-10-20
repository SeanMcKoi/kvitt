import { useCallback, useState } from "react";
import { Outlet } from "react-router-dom";

import Navbar from "../components/layout/Navbar";
import NotificationBell from "../components/notifications/NotificationBell";
import NotificationToast from "../components/notifications/NotificationToast";
import EditReceiptModal from "../components/receipts/EditReceiptModal";

import { useNotifications } from "../hooks/useNotifications";
import { getScan, submitScan } from "../services/receiptService";
import { emitReceiptCreated } from "../utils/receiptEvents";

import type { User } from "../types/auth";
import type { AppNotification } from "../types/notification";
import type { Receipt } from "../types/receipt";
import type { ReceiptScan } from "../types/scan";

interface AppLayoutProps {
    user: User;
    token: string;
    onLogout: () => void;
}

interface Toast {
    title: string;
    message?: string | null;
    notification?: AppNotification;
}

interface Review {
    notification: AppNotification;
    scan: ReceiptScan;
}

function draftToReceipt(scan: ReceiptScan): Receipt {
    const draft = scan.draft;

    return {
        id: 0,
        storeName: draft?.storeName ?? "",
        receiptDate: draft?.receiptDate ?? null,
        location: draft?.location ?? null,
        totalAmount: draft?.totalAmount ?? null,
        items:
            draft?.items.map((item) => ({
                id: 0,
                name: item.name,
                quantity: item.quantity,
                price: item.price,
            })) ?? [],
    };
}

export default function AppLayout({
    user,
    token,
    onLogout,
}: AppLayoutProps) {
    const [toast, setToast] = useState<Toast | null>(null);

    const [review, setReview] = useState<Review | null>(null);

    const [isSaving, setIsSaving] = useState(false);

    const handleNewNotifications = useCallback(
        (fresh: AppNotification[]) => {
            const latest = fresh[0];

            setToast({
                title:
                    fresh.length > 1
                        ? `${fresh.length} new notifications`
                        : latest.title,
                message: latest.message,
                notification: latest,
            });
        },
        []
    );

    const {
        notifications,
        unreadCount,
        pendingScanCount,
        markRead,
        markAllRead,
        dismiss,
        retry,
        hide,
    } = useNotifications(
        user.id,
        token,
        handleNewNotifications
    );

    const closeToast = useCallback(() => {
        setToast(null);
    }, []);

    const openNotification = async (
        notification: AppNotification
    ) => {
        setToast(null);

        if (!notification.read) {
            markRead(notification.id);
        }

        if (
            notification.type !== "RECEIPT_READY" ||
            !notification.scanId
        ) {
            return;
        }

        try {
            // The draft lives in receipt-service; the notification only points to it
            const scan = await getScan(
                notification.scanId,
                user.id,
                token
            );

            if (scan.status === "READY_FOR_REVIEW") {
                setReview({ notification, scan });
                return;
            }

            // Saved or discarded elsewhere, e.g. in another tab
            hide(notification);

            setToast({
                title:
                    scan.status === "SUBMITTED"
                        ? "Already saved"
                        : "Scan no longer available",
                message:
                    scan.status === "SUBMITTED"
                        ? "This receipt has already been added to your receipts."
                        : "This scanned receipt was discarded.",
            });
        } catch (error) {
            console.error(
                "Error loading scanned receipt:",
                error
            );

            setToast({
                title: "Couldn't open the receipt",
                message: "Please try again in a moment.",
            });
        }
    };

    const handleConfirmReceipt = async (
        receipt: Receipt
    ) => {
        if (!review) {
            return;
        }

        setIsSaving(true);

        try {
            // One call, safe to repeat: receipt-service creates the receipt at
            // most once per scan and then resolves the notification via Kafka
            const { receipt: savedReceipt, created } =
                await submitScan(
                    review.scan.scanId,
                    {
                        storeName: receipt.storeName,
                        receiptDate: receipt.receiptDate,
                        location: receipt.location,
                        totalAmount: receipt.totalAmount ?? 0,
                        items: receipt.items.map((item) => ({
                            name: item.name,
                            quantity: item.quantity,
                            price: item.price,
                        })),
                    },
                    user.id,
                    token
                );

            if (created) {
                emitReceiptCreated(savedReceipt);
            }

            hide(review.notification);

            setReview(null);

            setToast({
                title: "Receipt saved",
                message: `${savedReceipt.storeName} was added to your receipts.`,
            });
        } catch (error) {
            console.error(
                "Error saving scanned receipt:",
                error
            );

            alert(
                "Could not save the receipt. Please try again."
            );
        } finally {
            setIsSaving(false);
        }
    };

    const toastNotification = toast?.notification;

    const canReviewFromToast =
        toastNotification?.type === "RECEIPT_READY";

    return (
        <div className="min-h-screen bg-gradient-to-br from-[#c4b5fd] via-[#a78bfa] to-[#8b5cf6] px-4 py-4 sm:px-6">
            <div className="mx-auto w-full max-w-6xl px-4 py-6 sm:px-6 lg:px-8">

                <Navbar
                    userEmail={user.email}
                    onLogout={onLogout}
                    actions={
                        <NotificationBell
                            notifications={notifications}
                            unreadCount={unreadCount}
                            pendingScanCount={pendingScanCount}
                            onOpen={openNotification}
                            onDismiss={dismiss}
                            onRetry={retry}
                            onMarkAllRead={markAllRead}
                        />
                    }
                />

                <main className="mt-8">
                    <Outlet />
                </main>

            </div>

            {toast && (
                <NotificationToast
                    title={toast.title}
                    message={toast.message}
                    actionLabel={
                        canReviewFromToast
                            ? "Verify receipt"
                            : undefined
                    }
                    onAction={
                        canReviewFromToast && toastNotification
                            ? () =>
                                openNotification(
                                    toastNotification
                                )
                            : undefined
                    }
                    onClose={closeToast}
                />
            )}

            {review && (
                <EditReceiptModal
                    key={`scan-${review.scan.scanId}`}
                    receipt={draftToReceipt(review.scan)}
                    isSaving={isSaving}
                    title="Verify Scanned Receipt"
                    confirmLabel="Confirm & Save"
                    userId={user.id}
                    token={token}
                    onCancel={() => setReview(null)}
                    onConfirm={handleConfirmReceipt}
                />
            )}
        </div>
    );
}
