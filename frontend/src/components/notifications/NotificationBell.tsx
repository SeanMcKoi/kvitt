import { useState } from "react";

import type { AppNotification } from "../../types/notification";

interface NotificationBellProps {
    notifications: AppNotification[];
    unreadCount: number;
    pendingScanCount: number;
    onOpen: (notification: AppNotification) => void;
    onDismiss: (notification: AppNotification) => void;
    onRetry: (notification: AppNotification) => void;
    onMarkAllRead: () => void;
}

function formatTimeAgo(createdAt: string, now: number): string {
    const seconds = Math.max(
        0,
        Math.round((now - new Date(createdAt).getTime()) / 1000)
    );

    if (seconds < 60) {
        return "just now";
    }

    const minutes = Math.round(seconds / 60);

    if (minutes < 60) {
        return `${minutes} min ago`;
    }

    const hours = Math.round(minutes / 60);

    if (hours < 24) {
        return `${hours} h ago`;
    }

    return new Date(createdAt).toLocaleDateString();
}

export default function NotificationBell({
    notifications,
    unreadCount,
    pendingScanCount,
    onOpen,
    onDismiss,
    onRetry,
    onMarkAllRead,
}: NotificationBellProps) {
    const [isOpen, setIsOpen] = useState(false);

    // Captured when the dropdown opens, so the relative times stay stable
    // while it is open.
    const [openedAt, setOpenedAt] = useState(0);

    const toggle = () => {
        setOpenedAt(Date.now());
        setIsOpen((open) => !open);
    };

    const handleOpen = (notification: AppNotification) => {
        setIsOpen(false);
        onOpen(notification);
    };

    return (
        <div className="relative">

            <button
                type="button"
                onClick={toggle}
                aria-label={
                    unreadCount > 0
                        ? `Notifications, ${unreadCount} unread`
                        : "Notifications"
                }
                aria-expanded={isOpen}
                className="relative flex w-auto items-center rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm font-medium text-slate-700 shadow-sm transition hover:border-slate-300 hover:bg-slate-50"
            >
                <span className="text-lg leading-none">
                    🔔
                </span>

                {unreadCount > 0 && (
                    <span className="absolute -right-1.5 -top-1.5 flex h-5 min-w-5 items-center justify-center rounded-full bg-red-500 px-1 text-xs font-bold text-white">
                        {unreadCount > 9 ? "9+" : unreadCount}
                    </span>
                )}

                {unreadCount === 0 && pendingScanCount > 0 && (
                    <span className="absolute -right-1 -top-1 h-3 w-3 animate-pulse rounded-full bg-indigo-500" />
                )}
            </button>

            {isOpen && (
                <>
                    {/* Backdrop */}

                    <button
                        type="button"
                        aria-label="Close notifications"
                        onClick={() => setIsOpen(false)}
                        className="fixed inset-0 z-10 h-full w-full cursor-default bg-transparent"
                    />

                    {/* Dropdown */}

                    <div className="absolute right-0 z-20 mt-2 w-80 max-w-[calc(100vw-2rem)] overflow-hidden rounded-xl border border-slate-200 bg-white shadow-lg">

                        <div className="flex items-center justify-between border-b border-slate-100 px-4 py-3">
                            <p className="text-sm font-semibold text-slate-800">
                                Notifications
                            </p>

                            {unreadCount > 0 && (
                                <button
                                    type="button"
                                    onClick={onMarkAllRead}
                                    className="w-auto text-xs font-medium text-indigo-600 hover:text-indigo-700"
                                >
                                    Mark all read
                                </button>
                            )}
                        </div>

                        <div className="max-h-96 overflow-y-auto">

                            {pendingScanCount > 0 && (
                                <div className="flex items-center gap-3 border-b border-slate-100 bg-indigo-50/60 px-4 py-3">
                                    <span className="h-4 w-4 shrink-0 animate-spin rounded-full border-2 border-indigo-200 border-t-indigo-600" />

                                    <p className="text-sm text-slate-700">
                                        {pendingScanCount === 1
                                            ? "Scanning 1 receipt…"
                                            : `Scanning ${pendingScanCount} receipts…`}
                                        <span className="block text-xs text-slate-500">
                                            We'll let you know when it's ready.
                                        </span>
                                    </p>
                                </div>
                            )}

                            {notifications.length === 0 &&
                                pendingScanCount === 0 && (
                                <p className="px-4 py-8 text-center text-sm text-slate-500">
                                    No notifications yet.
                                </p>
                            )}

                            {notifications.map((notification) => {
                                const isReady =
                                    notification.type ===
                                    "RECEIPT_READY";

                                return (
                                    <div
                                        key={notification.id}
                                        className={`group flex items-start gap-3 border-b border-slate-100 px-4 py-3 last:border-b-0 ${
                                            notification.read
                                                ? "bg-white"
                                                : "bg-indigo-50/40"
                                        }`}
                                    >
                                        <button
                                            type="button"
                                            onClick={() =>
                                                handleOpen(
                                                    notification
                                                )
                                            }
                                            className="flex flex-1 items-start gap-3 bg-transparent p-0 text-left hover:bg-transparent"
                                        >
                                            <span className="mt-0.5 text-lg leading-none">
                                                {isReady ? "🧾" : "⚠️"}
                                            </span>

                                            <span className="min-w-0 flex-1">
                                                <span className="flex items-center gap-2">
                                                    <span className="text-sm font-semibold text-slate-800">
                                                        {notification.title}
                                                    </span>

                                                    {!notification.read && (
                                                        <span className="h-2 w-2 shrink-0 rounded-full bg-indigo-500" />
                                                    )}
                                                </span>

                                                {notification.message && (
                                                    <span className="mt-0.5 block text-sm text-slate-600">
                                                        {notification.message}
                                                    </span>
                                                )}

                                                <span className="mt-1 block text-xs text-slate-400">
                                                    {formatTimeAgo(
                                                        notification.createdAt,
                                                        openedAt
                                                    )}
                                                    {isReady &&
                                                        " · Click to verify"}
                                                </span>
                                            </span>
                                        </button>

                                        {!isReady && notification.scanId && (
                                            <button
                                                type="button"
                                                onClick={() => {
                                                    setIsOpen(false);
                                                    onRetry(notification);
                                                }}
                                                className="w-auto shrink-0 rounded-md bg-indigo-50 px-2 py-1 text-xs font-semibold text-indigo-700 transition hover:bg-indigo-100"
                                            >
                                                Try again
                                            </button>
                                        )}

                                        <button
                                            type="button"
                                            onClick={() =>
                                                onDismiss(
                                                    notification
                                                )
                                            }
                                            aria-label={
                                                notification.scanId
                                                    ? "Discard scan"
                                                    : "Dismiss notification"
                                            }
                                            title={
                                                notification.scanId
                                                    ? "Discard this scanned receipt"
                                                    : "Dismiss"
                                            }
                                            className="w-auto rounded-md px-1.5 text-slate-400 transition hover:bg-slate-100 hover:text-slate-600"
                                        >
                                            ×
                                        </button>
                                    </div>
                                );
                            })}
                        </div>
                    </div>
                </>
            )}

        </div>
    );
}
