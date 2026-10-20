import { useEffect } from "react";

const AUTO_CLOSE_MS = 8000;

interface NotificationToastProps {
    title: string;
    message?: string | null;
    actionLabel?: string;
    onAction?: () => void;
    onClose: () => void;
}

export default function NotificationToast({
    title,
    message,
    actionLabel,
    onAction,
    onClose,
}: NotificationToastProps) {
    useEffect(() => {
        const timer = window.setTimeout(
            onClose,
            AUTO_CLOSE_MS
        );

        return () => window.clearTimeout(timer);
    }, [onClose]);

    return (
        <div
            role="status"
            className="fixed bottom-4 right-4 z-40 w-[calc(100vw-2rem)] max-w-sm rounded-xl border border-slate-200 bg-white p-4 shadow-lg"
        >
            <div className="flex items-start gap-3">
                <div className="min-w-0 flex-1">
                    <p className="text-sm font-semibold text-slate-800">
                        {title}
                    </p>

                    {message && (
                        <p className="mt-0.5 text-sm text-slate-600">
                            {message}
                        </p>
                    )}

                    {actionLabel && onAction && (
                        <button
                            type="button"
                            onClick={onAction}
                            className="mt-3 w-auto rounded-lg bg-indigo-600 px-3 py-1.5 text-xs font-semibold text-white transition hover:bg-indigo-700"
                        >
                            {actionLabel}
                        </button>
                    )}
                </div>

                <button
                    type="button"
                    onClick={onClose}
                    aria-label="Close"
                    className="w-auto rounded-md px-1.5 text-slate-400 transition hover:bg-slate-100 hover:text-slate-600"
                >
                    ×
                </button>
            </div>
        </div>
    );
}
