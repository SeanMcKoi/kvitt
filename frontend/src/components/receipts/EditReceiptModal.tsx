import {
    useEffect,
    useRef,
    useState,
    type FormEvent,
    type KeyboardEvent,
} from "react";

import { getMerchants } from "../../services/receiptService";

import type { Receipt } from "../../types/receipt";

interface EditReceiptModalProps {
    receipt: Receipt;
    isSaving: boolean;
    title: string;
    confirmLabel: string;
    userId: number;
    token: string;
    onCancel: () => void;
    onConfirm: (receipt: Receipt) => void;
}

interface EditableItem {
    id: number;
    name: string;
    quantity: number;
    price: number;
}

export default function EditReceiptModal({
                                             receipt,
                                             isSaving,
                                             title,
                                             confirmLabel,
                                             userId,
                                             token,
                                             onCancel,
                                             onConfirm,
                                         }: EditReceiptModalProps) {
    const [merchants, setMerchants] = useState<string[]>([]);
    const [isLoadingMerchants, setIsLoadingMerchants] =
        useState(true);

    const [storeName, setStoreName] = useState(
        receipt.storeName || ""
    );

    const [storeMode, setStoreMode] = useState<
        "auto" | "manual"
    >(
        receipt.storeName
            ? "auto"
            : "manual"
    );

    const [receiptDate, setReceiptDate] = useState(
        receipt.receiptDate || ""
    );

    const [location, setLocation] = useState(
        receipt.location || ""
    );

    const [items, setItems] = useState<EditableItem[]>(
        receipt.items?.map((item) => ({
            id: item.id,
            name: item.name,
            quantity: item.quantity,
            price: item.price,
        })) || []
    );

    const itemNameRefs = useRef<
        Array<HTMLInputElement | null>
    >([]);

    const quantityRefs = useRef<
        Array<HTMLInputElement | null>
    >([]);

    const priceRefs = useRef<
        Array<HTMLInputElement | null>
    >([]);

    useEffect(() => {
        let cancelled = false;

        async function fetchMerchants() {
            try {
                const data = await getMerchants(
                    userId,
                    token
                );

                if (cancelled) {
                    return;
                }

                setMerchants(data);
            } catch (error) {
                if (cancelled) {
                    return;
                }

                console.error(
                    "Error fetching merchants:",
                    error
                );

                setMerchants([]);
            } finally {
                if (!cancelled) {
                    setIsLoadingMerchants(false);
                }
            }
        }

        fetchMerchants();

        return () => {
            cancelled = true;
        };
    }, [userId, token]);

    const matchingMerchant = merchants.find(
        (merchant) =>
            merchant.toLowerCase() ===
            storeName.trim().toLowerCase()
    );

    const isManualStore =
        storeMode === "manual";

    const updateItem = (
        index: number,
        field: keyof EditableItem,
        value: string
    ) => {
        setItems((currentItems) =>
            currentItems.map((item, itemIndex) => {
                if (itemIndex !== index) {
                    return item;
                }

                if (field === "name") {
                    return {
                        ...item,
                        name: value,
                    };
                }

                const numberValue =
                    value === ""
                        ? 0
                        : Number(value);

                return {
                    ...item,
                    [field]: numberValue,
                };
            })
        );
    };

    const addItem = () => {
        setItems((currentItems) => [
            ...currentItems,
            {
                id: 0,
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

    const total = items.reduce(
        (sum, item) =>
            sum + item.price * item.quantity,
        0
    );

    const hasInvalidItem = items.some(
        (item) =>
            !item.name.trim() ||
            item.quantity <= 0 ||
            item.price <= 0
    );

    const isStoreInvalid =
        !storeName.trim();

    const saveReceipt = () => {
        if (
            isStoreInvalid ||
            hasInvalidItem ||
            isSaving ||
            items.length === 0
        ) {
            return;
        }

        const updatedReceipt: Receipt = {
            ...receipt,
            storeName:
                matchingMerchant ||
                storeName.trim(),
            receiptDate:
                receiptDate || null,
            location:
                location.trim() || null,
            totalAmount: total,
            items: items.map((item) => ({
                id: item.id,
                name: item.name.trim(),
                quantity: item.quantity,
                price: item.price,
            })),
        };

        onConfirm(updatedReceipt);
    };

    const focusNextItemName = (
        index: number
    ) => {
        const nextIndex = index + 1;

        if (nextIndex >= items.length) {
            addItem();

            setTimeout(() => {
                itemNameRefs.current[
                    nextIndex
                    ]?.focus();
            }, 0);

            return;
        }

        itemNameRefs.current[
            nextIndex
            ]?.focus();
    };

    const handleItemKeyDown = (
        event: KeyboardEvent<HTMLInputElement>,
        index: number,
        field: "name" | "quantity" | "price"
    ) => {
        if (event.key !== "Enter") {
            return;
        }

        event.preventDefault();

        if (
            event.shiftKey ||
            event.ctrlKey
        ) {
            saveReceipt();
            return;
        }

        if (field === "name") {
            quantityRefs.current[
                index
                ]?.focus();

            return;
        }

        if (field === "quantity") {
            priceRefs.current[
                index
                ]?.focus();

            return;
        }

        if (field === "price") {
            focusNextItemName(index);
        }
    };

    const handleSubmit = (
        event: FormEvent<HTMLFormElement>
    ) => {
        event.preventDefault();
        saveReceipt();
    };

    return (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 px-4 py-6">
            <div className="max-h-[90vh] w-full max-w-3xl overflow-y-auto rounded-2xl bg-white shadow-xl">
                <div className="border-b border-gray-200 px-6 py-5">
                    <h2 className="text-xl font-bold text-gray-900">
                        {title}
                    </h2>

                    <p className="mt-1 text-sm text-gray-500">
                        Check the receipt information
                        before saving.
                    </p>
                </div>

                <form
                    onSubmit={handleSubmit}
                    className="space-y-6 px-6 py-6"
                >
                    <div>
                        <label className="mb-2 block text-sm font-semibold text-gray-900">
                            Store
                        </label>

                        {!isManualStore ? (
                            <div className="flex gap-2">
                                <select
                                    value={
                                        matchingMerchant ||
                                        ""
                                    }
                                    onChange={(event) => {
                                        setStoreMode(
                                            "auto"
                                        );

                                        setStoreName(
                                            event.target
                                                .value
                                        );
                                    }}
                                    disabled={
                                        isLoadingMerchants
                                    }
                                    className="flex-1 rounded-lg border border-gray-300 bg-white px-3 py-2.5 text-sm outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-100 disabled:bg-gray-100"
                                >
                                    <option value="">
                                        {isLoadingMerchants
                                            ? "Loading stores..."
                                            : "Select store"}
                                    </option>

                                    {merchants.map(
                                        (merchant) => (
                                            <option
                                                key={merchant}
                                                value={
                                                    merchant
                                                }
                                            >
                                                {merchant}
                                            </option>
                                        )
                                    )}
                                </select>

                                <button
                                    type="button"
                                    onClick={() => {
                                        setStoreMode(
                                            "manual"
                                        );
                                        setStoreName("");
                                    }}
                                    className="rounded-lg border border-gray-300 px-3 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50"
                                >
                                    Other
                                </button>
                            </div>
                        ) : (
                            <div className="flex gap-2">
                                <input
                                    type="text"
                                    value={storeName}
                                    onChange={(event) => {
                                        setStoreName(
                                            event.target
                                                .value
                                        );
                                        setStoreMode(
                                            "manual"
                                        );
                                    }}
                                    placeholder="Enter store name"
                                    className="flex-1 rounded-lg border border-gray-300 px-3 py-2.5 text-sm outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-100"
                                />

                                <button
                                    type="button"
                                    onClick={() => {
                                        setStoreMode(
                                            "auto"
                                        );
                                        setStoreName("");
                                    }}
                                    className="rounded-lg border border-gray-300 px-3 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50"
                                >
                                    Choose store
                                </button>
                            </div>
                        )}

                        {isStoreInvalid && (
                            <p className="mt-1 text-xs text-red-500">
                                Store name is required.
                            </p>
                        )}
                    </div>

                    <div>
                        <label className="mb-2 block text-sm font-semibold text-gray-900">
                            Receipt date
                        </label>

                        <input
                            type="date"
                            value={receiptDate}
                            onChange={(event) =>
                                setReceiptDate(
                                    event.target.value
                                )
                            }
                            className="rounded-lg border border-gray-300 px-3 py-2.5 text-sm outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-100"
                        />
                    </div>

                    <div>
                        <label className="mb-2 block text-sm font-semibold text-gray-900">
                            Location
                        </label>

                        <input
                            type="text"
                            value={location}
                            onChange={(event) =>
                                setLocation(
                                    event.target.value
                                )
                            }
                            placeholder="Enter location"
                            className="w-full rounded-lg border border-gray-300 px-3 py-2.5 text-sm outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-100"
                        />
                    </div>

                    <div>
                        <div className="mb-3 flex items-center justify-between">
                            <h3 className="text-sm font-semibold text-gray-900">
                                Items
                            </h3>

                            <button
                                type="button"
                                onClick={addItem}
                                className="rounded-lg bg-indigo-50 px-3 py-2 text-xs font-semibold text-indigo-700 hover:bg-indigo-100"
                            >
                                + Add item
                            </button>
                        </div>

                        <div className="space-y-3">
                            {items.map(
                                (item, index) => (
                                    <div
                                        key={`${item.id}-${index}`}
                                        className="rounded-xl border border-gray-200 p-4"
                                    >
                                        <div className="grid gap-3 sm:grid-cols-[1fr_100px_120px_auto]">
                                            <div>
                                                <label className="mb-1 block text-xs text-gray-500">
                                                    Item
                                                </label>

                                                <input
                                                    ref={(
                                                        element
                                                    ) => {
                                                        itemNameRefs.current[
                                                            index
                                                            ] =
                                                            element;
                                                    }}
                                                    type="text"
                                                    value={
                                                        item.name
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
                                                        handleItemKeyDown(
                                                            event,
                                                            index,
                                                            "name"
                                                        )
                                                    }
                                                    placeholder="Item name"
                                                    className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-100"
                                                />
                                            </div>

                                            <div>
                                                <label className="mb-1 block text-xs text-gray-500">
                                                    Quantity
                                                </label>

                                                <input
                                                    ref={(
                                                        element
                                                    ) => {
                                                        quantityRefs.current[
                                                            index
                                                            ] =
                                                            element;
                                                    }}
                                                    type="number"
                                                    min="0.01"
                                                    step="0.01"
                                                    value={
                                                        item.quantity ===
                                                        0
                                                            ? ""
                                                            : item.quantity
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
                                                        handleItemKeyDown(
                                                            event,
                                                            index,
                                                            "quantity"
                                                        )
                                                    }
                                                    className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-100"
                                                />
                                            </div>

                                            <div>
                                                <label className="mb-1 block text-xs text-gray-500">
                                                    Price
                                                </label>

                                                <input
                                                    ref={(
                                                        element
                                                    ) => {
                                                        priceRefs.current[
                                                            index
                                                            ] =
                                                            element;
                                                    }}
                                                    type="number"
                                                    min="0.01"
                                                    step="0.01"
                                                    value={
                                                        item.price ===
                                                        0
                                                            ? ""
                                                            : item.price
                                                    }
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
                                                        handleItemKeyDown(
                                                            event,
                                                            index,
                                                            "price"
                                                        )
                                                    }
                                                    className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-100"
                                                />
                                            </div>

                                            <div className="flex items-end">
                                                <button
                                                    type="button"
                                                    onClick={() =>
                                                        removeItem(
                                                            index
                                                        )
                                                    }
                                                    className="w-full rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-xs font-medium text-red-600 hover:bg-red-100 sm:w-auto"
                                                >
                                                    Remove
                                                </button>
                                            </div>
                                        </div>

                                        {(
                                            !item.name.trim() ||
                                            item.quantity <=
                                            0 ||
                                            item.price <= 0
                                        ) && (
                                            <p className="mt-2 text-xs text-red-500">
                                                Item name,
                                                quantity and
                                                price must all
                                                be filled in.
                                            </p>
                                        )}
                                    </div>
                                )
                            )}
                        </div>

                        {items.length === 0 && (
                            <p className="rounded-lg bg-gray-50 p-4 text-center text-sm text-gray-500">
                                No items. Add at least one
                                item before saving.
                            </p>
                        )}
                    </div>

                    <div className="flex items-center justify-between border-t border-gray-200 pt-4">
                        <span className="font-semibold text-gray-900">
                            Total
                        </span>

                        <span className="text-lg font-bold text-gray-900">
                            {total.toFixed(2)} kr
                        </span>
                    </div>

                    <div className="flex justify-end gap-3 border-t border-gray-200 pt-5">
                        <button
                            type="button"
                            onClick={onCancel}
                            disabled={isSaving}
                            className="rounded-lg border border-gray-300 px-5 py-2.5 text-sm font-medium text-gray-700 transition hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                            Cancel
                        </button>

                        <button
                            type="submit"
                            disabled={
                                isSaving ||
                                isStoreInvalid ||
                                hasInvalidItem ||
                                items.length === 0
                            }
                            className="rounded-lg bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                            {isSaving
                                ? "Saving..."
                                : confirmLabel}
                        </button>
                    </div>
                </form>
            </div>
        </div>
    );
}