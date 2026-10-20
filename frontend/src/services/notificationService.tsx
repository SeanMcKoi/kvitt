import type { AppNotification } from "../types/notification";

const API_URL = "http://localhost:8080/api";

export async function getNotifications(
    userId: number,
    token: string
): Promise<AppNotification[]> {
    const response = await fetch(`${API_URL}/notifications`, {
        headers: {
            Authorization: `Bearer ${token}`,
            "X-User-Id": userId.toString(),
        },
    });

    if (!response.ok) {
        const errorText = await response.text();

        throw new Error(
            `Failed to fetch notifications: ${response.status} ${errorText}`
        );
    }

    return response.json();
}

export async function markNotificationRead(
    notificationId: number,
    userId: number,
    token: string
): Promise<AppNotification> {
    const response = await fetch(
        `${API_URL}/notifications/${notificationId}/read`,
        {
            method: "PUT",
            headers: {
                Authorization: `Bearer ${token}`,
                "X-User-Id": userId.toString(),
            },
        }
    );

    if (!response.ok) {
        const errorText = await response.text();

        throw new Error(
            `Failed to mark notification as read: ${response.status} ${errorText}`
        );
    }

    return response.json();
}

export async function markAllNotificationsRead(
    userId: number,
    token: string
): Promise<void> {
    const response = await fetch(`${API_URL}/notifications/read-all`, {
        method: "PUT",
        headers: {
            Authorization: `Bearer ${token}`,
            "X-User-Id": userId.toString(),
        },
    });

    if (!response.ok) {
        const errorText = await response.text();

        throw new Error(
            `Failed to mark notifications as read: ${response.status} ${errorText}`
        );
    }
}

export async function dismissNotification(
    notificationId: number,
    userId: number,
    token: string
): Promise<void> {
    const response = await fetch(
        `${API_URL}/notifications/${notificationId}`,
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
            `Failed to dismiss notification: ${response.status} ${errorText}`
        );
    }
}

/**
 * Listens to the notification stream (Server-Sent Events) and calls onEvent
 * with each event's name ("ready" when connected, "changed" when the user's
 * notifications change). Resolves when the server closes the stream; rejects
 * when the connection fails.
 *
 * Uses fetch rather than EventSource, because EventSource can't send the
 * Authorization header, and a token in the URL would end up in logs.
 */
export async function listenToNotificationStream(
    userId: number,
    token: string,
    onEvent: (eventName: string) => void,
    signal: AbortSignal
): Promise<void> {
    const response = await fetch(`${API_URL}/notifications/stream`, {
        headers: {
            Accept: "text/event-stream",
            Authorization: `Bearer ${token}`,
            "X-User-Id": userId.toString(),
        },
        signal,
    });

    if (!response.ok || !response.body) {
        throw new Error(
            `Failed to open notification stream: ${response.status}`
        );
    }

    const reader = response.body
        .pipeThrough(new TextDecoderStream())
        .getReader();

    let buffer = "";

    for (;;) {
        const { value, done } = await reader.read();

        if (done) {
            return;
        }

        buffer += value.replace(/\r\n/g, "\n");

        // Events are separated by a blank line
        let boundary = buffer.indexOf("\n\n");

        while (boundary >= 0) {
            const block = buffer.slice(0, boundary);
            buffer = buffer.slice(boundary + 2);

            const eventLine = block
                .split("\n")
                .find((line) => line.startsWith("event:"));

            // Lines starting with ":" are keep-alive comments
            if (eventLine) {
                onEvent(eventLine.slice("event:".length).trim());
            }

            boundary = buffer.indexOf("\n\n");
        }
    }
}
