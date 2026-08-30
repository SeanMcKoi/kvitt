import type { Receipt } from "../../types/receipt";

interface ReceiptCardProps {
    receipt: Receipt;
    isSelected: boolean;
    onClick: () => void;
    onDelete: (receiptId: number) => void;
}

function formatDate(
    date: string | null
): string {
    if (!date) {
        return "Unknown date";
    }

    const [year, month, day] =
        date.split("-");

    return `${day}.${month}.${year}`;
}

export default function ReceiptCard({
                                        receipt,
                                        isSelected,
                                        onClick,
                                        onDelete,
                                    }: ReceiptCardProps) {
    return (
        <div className="overflow-hidden rounded-2xl border border-gray-200 bg-white shadow-sm">
            <button
                type="button"
                onClick={onClick}
                className="flex w-full items-center justify-between px-5 py-4 text-left transition hover:bg-gray-50"
            >
                <div className="flex items-center gap-3">
                    <strong className="font-semibold text-gray-900">
                        {receipt.storeName}
                    </strong>

                    <span className="text-sm text-gray-500">
                        {formatDate(
                            receipt.receiptDate
                        )}
                    </span>
                </div>

                <span className="text-gray-400">
                    {isSelected
                        ? "▲"
                        : "▼"}
                </span>
            </button>

            {isSelected && (
                <div className="border-t border-gray-200 px-5 py-4">
                    <h3 className="mb-3 font-semibold text-gray-900">
                        Items
                    </h3>

                    {receipt.items &&
                    receipt.items.length > 0 ? (
                        <ul className="space-y-2">
                            {receipt.items.map(
                                (item) => (
                                    <li
                                        key={item.id}
                                        className="flex justify-between text-sm text-gray-600"
                                    >
                                        <span>
                                            <strong className="text-gray-900">
                                                {item.name}
                                            </strong>

                                            {" × "}

                                            {item.quantity}
                                        </span>

                                        <span>
                                            {item.price.toFixed(
                                                2
                                            )}{" "}
                                            kr
                                        </span>
                                    </li>
                                )
                            )}
                        </ul>
                    ) : (
                        <p className="text-sm text-gray-500">
                            No items found for
                            this receipt.
                        </p>
                    )}

                    {receipt.totalAmount !==
                        null && (
                            <div className="mt-4 border-t border-gray-100 pt-4">
                                <div className="flex justify-between">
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
                            </div>
                        )}

                    <div className="mt-5 flex justify-end border-t border-gray-100 pt-4">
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
                            className="rounded-lg border border-red-200 bg-red-50 px-4 py-2 text-sm font-medium text-red-600 transition hover:bg-red-100"
                        >
                            Delete receipt
                        </button>
                    </div>
                </div>
            )}
        </div>
    );
}