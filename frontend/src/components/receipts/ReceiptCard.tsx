import type { Receipt } from "../../types/receipt";

interface ReceiptCardProps {
    receipt: Receipt;
    isSelected: boolean;
    onClick: () => void;
    onDelete: (receiptId: number) => void;
    onEdit: (receipt: Receipt) => void;
}

function formatDate(date: string | null): string {
    if (!date) return "Unknown date";

    const [year, month, day] = date.split("-");

    return `${day}.${month}.${year}`;
}

function formatItemName(name: string): string {
    if (!name) return "";

    if (name.toLowerCase() === "pant") {
        return "Deposit (Pant)";
    }

    return name
        .toLowerCase()
        .split(" ")
        .map((word) => {
            if (
                word.includes("0,5l") ||
                word.includes("0,33l")
            ) {
                return word.toUpperCase();
            }

            return (
                word.charAt(0).toUpperCase() +
                word.slice(1)
            );
        })
        .join(" ");
}

export default function ReceiptCard({
                                        receipt,
                                        isSelected,
                                        onClick,
                                        onDelete,
                                        onEdit,
                                    }: ReceiptCardProps) {
    return (
        <div className="overflow-hidden rounded-2xl border border-gray-200 bg-white shadow-sm transition hover:shadow-md">
            <button
                type="button"
                onClick={onClick}
                className="flex w-full items-center justify-between px-5 py-4 text-left transition hover:bg-gray-50/80"
            >
                <div className="flex items-center gap-3">
                    <strong className="font-semibold text-gray-900">
                        {receipt.storeName || "Store"}
                    </strong>

                    <span className="text-sm text-gray-500">
        {formatDate(receipt.receiptDate)}
    </span>

                    {receipt.location && (
                        <span className="text-sm text-gray-400">
            • {receipt.location}
        </span>
                    )}
                </div>

                <div className="flex items-center gap-4">
                    {receipt.totalAmount !== null && (
                        <span className="font-semibold text-gray-900">
                            {receipt.totalAmount.toFixed(
                                2
                            )}{" "}
                            kr
                        </span>
                    )}

                    <span className="text-xs text-gray-400">
                        {isSelected ? "▲" : "▼"}
                    </span>
                </div>
            </button>

            {isSelected && (
                <div className="border-t border-gray-200 px-5 py-4">
                    <h3 className="mb-3 text-sm font-semibold text-gray-900">
                        Items
                    </h3>

                    {receipt.items &&
                    receipt.items.length > 0 ? (
                        <div className="divide-y divide-gray-100 border-b border-gray-100 pb-2">
                            {receipt.items.map(
                                (item, index) => {
                                    const isPant =
                                        item.name
                                            .toLowerCase()
                                            .includes(
                                                "pant"
                                            );

                                    return (
                                        <div
                                            key={
                                                item.id ||
                                                index
                                            }
                                            className="flex items-center justify-between py-2 text-sm"
                                        >
                                            <div className="flex items-center gap-2">
                                                <span
                                                    className={
                                                        isPant
                                                            ? "text-gray-400"
                                                            : "font-medium text-gray-900"
                                                    }
                                                >
                                                    {formatItemName(
                                                        item.name
                                                    )}
                                                </span>

                                                {item.quantity >
                                                    1 && (
                                                        <span className="text-xs font-medium text-gray-500">
                                                        ×{" "}
                                                            {
                                                                item.quantity
                                                            }
                                                    </span>
                                                    )}
                                            </div>

                                            <span
                                                className={
                                                    isPant
                                                        ? "text-gray-400"
                                                        : "font-medium text-gray-900"
                                                }
                                            >
                                                {item.price.toFixed(
                                                    2
                                                )}{" "}
                                                kr
                                            </span>
                                        </div>
                                    );
                                }
                            )}
                        </div>
                    ) : (
                        <p className="py-2 text-sm text-gray-500">
                            No items found for this
                            receipt.
                        </p>
                    )}

                    {receipt.totalAmount !== null && (
                        <div className="mt-3 flex justify-between pt-2">
                            <span className="font-semibold text-gray-900">
                                Total
                            </span>

                            <span className="font-semibold text-gray-900">
                                {receipt.totalAmount.toFixed(
                                    2
                                )}{" "}
                                kr
                            </span>
                        </div>
                    )}

                    <div className="mt-5 flex justify-end gap-2 border-t border-gray-100 pt-4">
                        <button
                            type="button"
                            onClick={(event) => {
                                event.stopPropagation();

                                onEdit(receipt);
                            }}
                            className="rounded-lg border border-indigo-200 bg-indigo-50 px-4 py-2 text-xs font-medium text-indigo-600 transition hover:bg-indigo-100"
                        >
                            Edit receipt
                        </button>

                        <button
                            type="button"
                            onClick={(event) => {
                                event.stopPropagation();

                                const confirmed =
                                    window.confirm(
                                        `Are you sure you want to delete the receipt from ${receipt.storeName}?`
                                    );

                                if (confirmed) {
                                    onDelete(
                                        receipt.id
                                    );
                                }
                            }}
                            className="rounded-lg border border-red-200 bg-red-50 px-4 py-2 text-xs font-medium text-red-600 transition hover:bg-red-100"
                        >
                            Delete receipt
                        </button>
                    </div>
                </div>
            )}
        </div>
    );
}