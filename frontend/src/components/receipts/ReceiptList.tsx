import { useState } from "react";

import type { Receipt } from "../../types/receipt";

import ReceiptCard from "./ReceiptCard";

interface ReceiptListProps {
    receipts: Receipt[];
    onDelete: (receiptId: number) => void;
    onEdit: (receipt: Receipt) => void;
}

export default function ReceiptList({
                                        receipts,
                                        onDelete,
                                        onEdit,
                                    }: ReceiptListProps) {
    const [
        selectedReceiptId,
        setSelectedReceiptId,
    ] = useState<number | null>(null);

    if (receipts.length === 0) {
        return (
            <div className="rounded-xl border border-dashed border-gray-300 bg-white p-8 text-center">
                <p className="text-gray-500">
                    No receipts found.
                </p>
            </div>
        );
    }

    const handleReceiptClick = (
        receiptId: number
    ) => {
        setSelectedReceiptId(
            (currentId) =>
                currentId === receiptId
                    ? null
                    : receiptId
        );
    };

    return (
        <div className="space-y-3">
            {receipts.map((receipt) => (
                <ReceiptCard
                    key={receipt.id}
                    receipt={receipt}
                    isSelected={
                        selectedReceiptId ===
                        receipt.id
                    }
                    onClick={() =>
                        handleReceiptClick(
                            receipt.id
                        )
                    }
                    onDelete={onDelete}
                    onEdit={onEdit}
                />
            ))}
        </div>
    );
}