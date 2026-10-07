import { useState } from "react";

import {
    createReceipt,
} from "../../services/receiptService";

import type { Receipt } from "../../types/receipt";

interface ManualReceiptFormProps {
    userId: number;
    token: string;
    onReceiptAdded: (
        receipt: Receipt
    ) => void;
}

interface ManualReceiptItem {
    name: string;
    quantity: number;
    price: number;
}

export default function ManualReceiptForm({
                                              userId,
                                              token,
                                              onReceiptAdded,
                                          }: ManualReceiptFormProps) {
    const [storeName, setStoreName] =
        useState("");

    const [items, setItems] = useState<
        ManualReceiptItem[]
    >([
        {
            name: "",
            quantity: 1,
            price: 0,
        },
    ]);

    const [isSaving, setIsSaving] =
        useState(false);

    const updateItem = (
        index: number,
        field: keyof ManualReceiptItem,
        value: string
    ) => {
        setItems((current) =>
            current.map((item, i) => {
                if (i !== index) return item;

                if (
                    field === "price" &&
                    value.length > 1 &&
                    value.startsWith("0")
                ) {
                    value = value.replace(/^0+/, "");
                }

                return {
                    ...item,
                    [field]:
                        field === "name"
                            ? value
                            : value === ""
                                ? 0
                                : Number(value),
                };
            })
        );
    };

    const addItem = () => {
        setItems((currentItems) => [
            ...currentItems,
            {
                name: "",
                quantity: 1,
                price: 0,
            },
        ]);
    };

    const removeItem = (index: number) => {
        setItems((currentItems) =>
            currentItems.filter(
                (_, itemIndex) =>
                    itemIndex !== index
            )
        );
    };

    const handleFormKeyDown = (
        event: React.KeyboardEvent<HTMLFormElement>
    ) => {
        if (event.key === "Enter" && event.shiftKey) {
            event.preventDefault();
            event.currentTarget.requestSubmit();
        }
    };

    const handleFieldKeyDown = (
        event: React.KeyboardEvent<HTMLInputElement>,
        index: number,
        field: "store" | "name" | "quantity" | "price"
    ) => {
        if (event.key !== "Enter" || event.shiftKey) {
            return;
        }

        event.preventDefault();

        if (field === "store") {
            document.getElementById("item-name-0")?.focus();
            return;
        }

        if (field === "name") {
            document.getElementById(`item-quantity-${index}`)?.focus();
            return;
        }

        if (field === "quantity") {
            document.getElementById(`item-price-${index}`)?.focus();
            return;
        }

        addItem();

        setTimeout(() => {
            document
                .getElementById(`item-name-${index + 1}`)
                ?.focus();
        }, 0);
    };

    const calculateTotal = () => {
        return items.reduce(
            (total, item) =>
                total +
                item.quantity * item.price,
            0
        );
    };

    const total = calculateTotal();

    const handleSubmit = async (
        event: React.FormEvent
    ) => {
        event.preventDefault();

        if (!storeName.trim()) {
            alert("Please enter a store name.");
            return;
        }

        if (items.length === 0) {
            alert(
                "Please add at least one item."
            );
            return;
        }

        const hasInvalidItem = items.some(
            (item) =>
                !item.name.trim() ||
                item.quantity <= 0 ||
                item.price <= 0
        );

        if (hasInvalidItem) {
            alert(
                "Please make sure all items have a name, valid quantity and price."
            );
            return;
        }

        setIsSaving(true);

        try {
            const newReceipt =
                await createReceipt(
                    storeName,
                    total,
                    items,
                    userId,
                    token
                );

            onReceiptAdded(newReceipt);

            setStoreName("");

            setItems([
                {
                    name: "",
                    quantity: 1,
                    price: 0,
                },
            ]);
        } catch (error) {
            console.error(
                "Manual entry error:",
                error
            );

            if (error instanceof Error) {
                alert(error.message);
            } else {
                alert(
                    "Failed to create receipt."
                );
            }
        } finally {
            setIsSaving(false);
        }
    };

    return (
        <section className="mb-8 rounded-xl border border-gray-200 bg-white p-6 shadow-sm">
            <div className="mb-6">
                <h3 className="text-lg font-semibold text-gray-900">
                    ✏️ Enter Manually
                </h3>

                <p className="mt-1 text-sm text-gray-500">
                    Add the items from your receipt
                    and the total will be calculated
                    automatically.
                </p>
            </div>

            <form
                onSubmit={handleSubmit}
                onKeyDown={handleFormKeyDown}
                className="space-y-6"
            >
                <div>
                    <label
                        htmlFor="store-name"
                        className="mb-1.5 block text-sm font-medium text-gray-700"
                    >
                        Store
                    </label>

                    <input
                        id="store-name"
                        type="text"
                        placeholder="e.g. KIWI"
                        value={storeName}
                        required
                        disabled={isSaving}
                        onChange={(event) =>
                            setStoreName(
                                event.target.value
                            )
                        }
                        onKeyDown={(event) =>
                            handleFieldKeyDown(
                                event,
                                0,
                                "store"
                            )
                        }
                        className="w-full rounded-lg border border-gray-300 px-4 py-3 text-gray-900 outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-500/20"
                    />
                </div>

                <div>
                    <div className="mb-3 flex items-center justify-between">
                        <label className="text-sm font-medium text-gray-700">
                            Items
                        </label>

                        <button
                            type="button"
                            onClick={addItem}
                            disabled={isSaving}
                            className="w-auto px-3 py-1.5 text-sm font-medium text-indigo-600 hover:text-indigo-700"
                        >
                            + Add item
                        </button>
                    </div>

                    <div className="space-y-3">
                        {items.map(
                            (item, index) => (
                                <div
                                    key={index}
                                    className="rounded-lg border border-gray-200 bg-gray-50 p-3"
                                >
                                    <div className="grid grid-cols-1 gap-3 sm:grid-cols-[1fr_100px_120px_auto] sm:items-end">
                                        <div>
                                            <label className="mb-1 block text-xs font-medium text-gray-500">
                                                Item
                                            </label>

                                            <input
                                                id={`item-name-${index}`}
                                                type="text"
                                                placeholder="e.g. Milk"
                                                value={
                                                    item.name
                                                }
                                                required
                                                disabled={
                                                    isSaving
                                                }
                                                onChange={(
                                                    event
                                                ) =>
                                                    updateItem(
                                                        index,
                                                        "name",
                                                        event
                                                            .target
                                                            .value
                                                    )
                                                }
                                                onKeyDown={(
                                                    event
                                                ) =>
                                                    handleFieldKeyDown(
                                                        event,
                                                        index,
                                                        "name"
                                                    )
                                                }
                                                className="w-full rounded-lg border border-gray-300 bg-white px-3 py-2.5 text-sm text-gray-900 outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-500/20"
                                            />
                                        </div>

                                        <div>
                                            <label className="mb-1 block text-xs font-medium text-gray-500">
                                                Quantity
                                            </label>

                                            <input
                                                id={`item-quantity-${index}`}
                                                type="number"
                                                min="1"
                                                step="1"
                                                value={
                                                    item.quantity
                                                }
                                                required
                                                disabled={
                                                    isSaving
                                                }
                                                onChange={(
                                                    event
                                                ) =>
                                                    updateItem(
                                                        index,
                                                        "quantity",
                                                        event
                                                            .target
                                                            .value
                                                    )
                                                }
                                                onKeyDown={(
                                                    event
                                                ) =>
                                                    handleFieldKeyDown(
                                                        event,
                                                        index,
                                                        "quantity"
                                                    )
                                                }
                                                className="w-full rounded-lg border border-gray-300 bg-white px-3 py-2.5 text-sm text-gray-900 outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-500/20"
                                            />
                                        </div>

                                        <div>
                                            <label className="mb-1 block text-xs font-medium text-gray-500">
                                                Price
                                            </label>

                                            <div className="relative">
                                                <input
                                                    id={`item-price-${index}`}
                                                    type="number"
                                                    min="0.01"
                                                    step="0.01"
                                                    value={
                                                        item.price
                                                    }
                                                    required
                                                    disabled={
                                                        isSaving
                                                    }
                                                    onFocus={(event) => {
                                                        if (
                                                            items[index].price ===
                                                            0
                                                        ) {
                                                            event.target.value =
                                                                "";
                                                        }
                                                    }}
                                                    onChange={(
                                                        event
                                                    ) =>
                                                        updateItem(
                                                            index,
                                                            "price",
                                                            event
                                                                .target
                                                                .value
                                                        )
                                                    }
                                                    onKeyDown={(
                                                        event
                                                    ) =>
                                                        handleFieldKeyDown(
                                                            event,
                                                            index,
                                                            "price"
                                                        )
                                                    }
                                                    className="w-full rounded-lg border border-gray-300 bg-white px-3 py-2.5 pr-10 text-sm text-gray-900 outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-500/20"
                                                />

                                                <span className="pointer-events-none absolute right-3 top-1/2 -translate-y-1/2 text-sm text-gray-400">
                                                    kr
                                                </span>
                                            </div>
                                        </div>

                                        <button
                                            type="button"
                                            onClick={() =>
                                                removeItem(
                                                    index
                                                )
                                            }
                                            disabled={
                                                isSaving ||
                                                items.length ===
                                                1
                                            }
                                            className="w-auto px-3 py-2.5 text-sm font-medium text-red-500 hover:text-red-600 disabled:cursor-not-allowed disabled:opacity-30"
                                        >
                                            Remove
                                        </button>
                                    </div>

                                    <div className="mt-3 flex justify-end border-t border-gray-200 pt-3">
                                        <span className="text-sm text-gray-500">
                                            Subtotal:{" "}
                                        </span>

                                        <span className="ml-2 text-sm font-semibold text-gray-900">
                                            {(
                                                item.quantity *
                                                item.price
                                            ).toFixed(
                                                2
                                            )}{" "}
                                            kr
                                        </span>
                                    </div>
                                </div>
                            )
                        )}
                    </div>
                </div>

                <div className="rounded-xl bg-gray-50 p-5">
                    <div className="flex items-center justify-between">
                        <span className="text-base font-medium text-gray-600">
                            Total
                        </span>

                        <span className="text-2xl font-bold text-gray-900">
                            {total.toFixed(2)} kr
                        </span>
                    </div>
                </div>

                <button
                    type="submit"
                    disabled={isSaving}
                    className="w-full rounded-lg bg-indigo-600 px-5 py-3 font-semibold text-white transition hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-50"
                >
                    {isSaving
                        ? "Saving..."
                        : "Save Receipt"}
                </button>
            </form>
        </section>
    );
}