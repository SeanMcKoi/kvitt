import { useCallback, useEffect, useRef, useState } from "react";

import {
    dismissNotification,
    getNotifications,
    listenToNotificationStream,
    markAllNotificationsRead,
    markNotificationRead,
} from "../services/notificationService";

import {
    discardScan,
    getScans,
    retryScan,
} from "../services/receiptService";

import { onScanSubmitted } from "../utils/receiptEvents";

import type { AppNotification } from "../types/notification";

// Without a live stream: poll quickly while a receipt is being scanned,
// slowly otherwise. With one, the server pushes every change, so polling is
// only a safety net.
const ACTIVE_POLL_MS = 3000;
const IDLE_POLL_MS = 15000;
const STREAM_FALLBACK_POLL_MS = 60000;

// Reconnect delays for the notification stream
const STREAM_RETRY_MIN_MS = 2000;
const STREAM_RETRY_MAX_MS = 30000;

export function useNotifications(
    userId: number,
    token: string,
    onNewNotifications: (notifications: AppNotification[]) => void
) {
    const [notifications, setNotifications] =
        useState<AppNotification[]>([]);

    // Scans still queued or being processed, as reported by receipt-service,
    // so the "Scanning…" indicator survives a page refresh.
    const [pendingScanCount, setPendingScanCount] = useState(0);

    // Ids seen in earlier polls, so only notifications that arrive while the
    // app is open trigger onNewNotifications. Null until the first poll.
    const knownIdsRef = useRef<Set<number> | null>(null);

    // Notifications the user just dismissed, discarded, retried or verified,
    // by id -> createdAt. notification-service resolves them shortly after
    // (via Kafka); until it does, a poll could still return them, so they are
    // filtered out here. A retried scan that completes re-raises the same
    // notification with a new createdAt, which is shown again.
    const hiddenRef = useRef<Map<number, string>>(new Map());

    const pendingCountRef = useRef(0);

    const streamConnectedRef = useRef(false);

    const scheduleRef = useRef<(delay: number) => void>(() => {});

    const onNewNotificationsRef = useRef(onNewNotifications);

    useEffect(() => {
        pendingCountRef.current = pendingScanCount;
    }, [pendingScanCount]);

    useEffect(() => {
        onNewNotificationsRef.current = onNewNotifications;
    }, [onNewNotifications]);

    useEffect(() => {
        let cancelled = false;
        let timer: number | undefined;

        const schedule = (delay: number) => {
            window.clearTimeout(timer);
            timer = window.setTimeout(poll, delay);
        };

        scheduleRef.current = schedule;

        async function poll() {
            try {
                const [data, activeScans] = await Promise.all([
                    getNotifications(userId, token),
                    getScans(
                        ["QUEUED", "PROCESSING"],
                        userId,
                        token
                    ),
                ]);

                if (cancelled) {
                    return;
                }

                const hidden = hiddenRef.current;

                const isHidden = (notification: AppNotification) =>
                    hidden.get(notification.id) === notification.createdAt;

                // Forget hidden entries the server has resolved or re-raised
                for (const [id, createdAt] of hidden) {
                    if (!data.some((notification) =>
                        notification.id === id &&
                        notification.createdAt === createdAt
                    )) {
                        hidden.delete(id);
                    }
                }

                const visible = data.filter(
                    (notification) => !isHidden(notification)
                );

                const knownIds = knownIdsRef.current;

                if (knownIds !== null) {
                    const fresh = visible.filter(
                        (notification) =>
                            !notification.read &&
                            !knownIds.has(notification.id)
                    );

                    if (fresh.length > 0) {
                        onNewNotificationsRef.current(fresh);
                    }
                }

                // A retried scan reuses its notification, so an id is only
                // "known" while it is visible
                knownIdsRef.current = new Set(
                    visible
                        .filter((notification) => !notification.read)
                        .map((notification) => notification.id)
                );

                setNotifications(visible);
                setPendingScanCount(activeScans.length);
                pendingCountRef.current = activeScans.length;
            } catch (error) {
                console.error(
                    "Error fetching notifications:",
                    error
                );
            }

            if (!cancelled) {
                schedule(
                    streamConnectedRef.current
                        ? STREAM_FALLBACK_POLL_MS
                        : pendingCountRef.current > 0
                            ? ACTIVE_POLL_MS
                            : IDLE_POLL_MS
                );
            }
        }

        schedule(0);

        // A new upload: poll soon so the "Scanning…" indicator shows up
        const unsubscribe = onScanSubmitted(() => {
            schedule(500);
        });

        return () => {
            cancelled = true;
            window.clearTimeout(timer);
            unsubscribe();
        };
    }, [userId, token]);

    // Live updates: the server sends "changed" whenever this user's
    // notifications change (in any tab), and the list is reloaded at once.
    useEffect(() => {
        let cancelled = false;
        let retryTimer: number | undefined;
        let retryDelay = STREAM_RETRY_MIN_MS;
        const controller = new AbortController();

        async function connect() {
            try {
                await listenToNotificationStream(
                    userId,
                    token,
                    (eventName) => {
                        if (eventName === "ready") {
                            // Connected: reload whatever changed while we were away
                            streamConnectedRef.current = true;
                            retryDelay = STREAM_RETRY_MIN_MS;
                        }

                        scheduleRef.current(0);
                    },
                    controller.signal
                );
            } catch (error) {
                if (cancelled) {
                    return;
                }

                console.warn(
                    "Notification stream disconnected; falling back to polling:",
                    error
                );
            }

            streamConnectedRef.current = false;

            if (!cancelled) {
                // Poll at the faster rate until the stream is back
                scheduleRef.current(0);

                retryTimer = window.setTimeout(connect, retryDelay);
                retryDelay = Math.min(retryDelay * 2, STREAM_RETRY_MAX_MS);
            }
        }

        connect();

        return () => {
            cancelled = true;
            streamConnectedRef.current = false;
            window.clearTimeout(retryTimer);
            controller.abort();
        };
    }, [userId, token]);

    const hide = useCallback((notification: AppNotification) => {
        hiddenRef.current.set(notification.id, notification.createdAt);

        setNotifications((current) =>
            current.filter(
                (other) => other.id !== notification.id
            )
        );
    }, []);

    const markRead = useCallback(
        async (notificationId: number) => {
            setNotifications((current) =>
                current.map((notification) =>
                    notification.id === notificationId
                        ? { ...notification, read: true }
                        : notification
                )
            );

            try {
                await markNotificationRead(
                    notificationId,
                    userId,
                    token
                );
            } catch (error) {
                console.error(
                    "Error marking notification as read:",
                    error
                );
            }
        },
        [userId, token]
    );

    const markAllRead = useCallback(async () => {
        setNotifications((current) =>
            current.map((notification) => ({
                ...notification,
                read: true,
            }))
        );

        try {
            await markAllNotificationsRead(userId, token);
        } catch (error) {
            console.error(
                "Error marking notifications as read:",
                error
            );
        }
    }, [userId, token]);

    /**
     * Removes a notification. For a receipt notification this discards the
     * scan itself (its draft and image); notification-service then resolves
     * the notification.
     */
    const dismiss = useCallback(
        async (notification: AppNotification) => {
            hide(notification);

            try {
                if (notification.scanId) {
                    await discardScan(
                        notification.scanId,
                        userId,
                        token
                    );
                } else {
                    await dismissNotification(
                        notification.id,
                        userId,
                        token
                    );
                }
            } catch (error) {
                // e.g. the scan was already saved as a receipt: just hide it
                console.error(
                    "Error discarding scan; dismissing the notification instead:",
                    error
                );

                await dismissNotification(
                    notification.id,
                    userId,
                    token
                ).catch(() => {});
            }
        },
        [hide, userId, token]
    );

    /** Queues a failed scan again, using the image receipt-service kept. */
    const retry = useCallback(
        async (notification: AppNotification) => {
            if (!notification.scanId) {
                return;
            }

            hide(notification);

            try {
                await retryScan(
                    notification.scanId,
                    userId,
                    token
                );
            } catch (error) {
                console.error("Error retrying scan:", error);

                hiddenRef.current.delete(notification.id);

                alert(
                    "Could not retry the scan. Please upload the receipt again."
                );
            }

            scheduleRef.current(500);
        },
        [hide, userId, token]
    );

    const unreadCount = notifications.filter(
        (notification) => !notification.read
    ).length;

    return {
        notifications,
        unreadCount,
        pendingScanCount,
        markRead,
        markAllRead,
        dismiss,
        retry,
        hide,
    };
}
