import { useState } from "react";

import { getPriceHistory } from "../services/analyticsService";
import type { PricePoint } from "../services/analyticsService";

export interface PriceHistoryState {
    itemName: string;
    points: PricePoint[] | null;
    error: boolean;
}

export function usePriceHistory(
    userId: number,
    token: string
) {
    const [history, setHistory] =
        useState<PriceHistoryState | null>(null);

    function open(
        itemName: string
    ) {
        setHistory({ itemName, points: null, error: false });

        getPriceHistory(userId, token, itemName)
            .then((points) => {
                setHistory((current) =>
                    current?.itemName === itemName ? { itemName, points, error: false } : current
                );
            })
            .catch(() => {
                setHistory((current) =>
                    current?.itemName === itemName ? { itemName, points: null, error: true } : current
                );
            });
    }

    function close() {
        setHistory(null);
    }

    return { history, open, close };
}
