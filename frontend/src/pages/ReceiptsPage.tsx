import { useEffect, useState } from "react";

import {
    getReceipts,
    createReceipt,
    updateReceipt,
    deleteReceipt,
} from "../services/receiptService";

import type { User } from "../types/auth";
import type { Receipt } from "../types/receipt";

import ReceiptList from "../components/receipts/ReceiptList";
import EditReceiptModal from "../components/receipts/EditReceiptModal";

interface ReceiptsPageProps {
    user: User;
    token: string;
}

export default function ReceiptsPage({
                                         user,
                                         token,
                                     }: ReceiptsPageProps) {
    const [dateFilter, setDateFilter] = useState("all");

    const [receipts, setReceipts] =
        useState<Receipt[]>([]);

    const [searchQuery, setSearchQuery] = useState("");

    const [isLoading, setIsLoading] =
        useState(true);

    const [editingReceipt, setEditingReceipt] =
        useState<Receipt | null>(null);

    const [isSaving, setIsSaving] =
        useState(false);

    const [editMode, setEditMode] = useState<
        "ocr" | "existing"
    >("existing");

    useEffect(() => {
        async function fetchReceipts() {
            try {
                const data =
                    await getReceipts(
                        user.id,
                        token
                    );

                setReceipts(data);
            } catch (error) {
                console.error(
                    "Error fetching receipts:",
                    error
                );

                setReceipts([]);
            } finally {
                setIsLoading(false);
            }
        }

        fetchReceipts();
    }, [user.id, token]);

    const handleDeleteReceipt = async (
        receiptId: number
    ) => {
        try {
            await deleteReceipt(
                receiptId,
                user.id,
                token
            );

            setReceipts(
                (currentReceipts) =>
                    currentReceipts.filter(
                        (receipt) =>
                            receipt.id !==
                            receiptId
                    )
            );
        } catch (error) {
            console.error(
                "Error deleting receipt:",
                error
            );

            alert(
                "Could not delete the receipt. Please try again."
            );
        }
    };

    const handleEditReceipt = (
        receipt: Receipt
    ) => {
        setEditMode("existing");
        setEditingReceipt(receipt);
    };

    const handleCancelEdit = () => {
        setEditingReceipt(null);
        setIsSaving(false);
    };

    const handleConfirmReceipt = async (
        receipt: Receipt
    ) => {
        setIsSaving(true);

        try {
            let savedReceipt: Receipt;

            if (editMode === "ocr") {
                savedReceipt =
                    await createReceipt(
                        receipt.storeName,
                        receipt.totalAmount ?? 0,
                        receipt.items.map(
                            (item) => ({
                                name: item.name,
                                quantity:
                                item.quantity,
                                price: item.price,
                            })
                        ),
                        user.id,
                        token,
                        receipt.receiptDate,
                        receipt.location
                    );

                setReceipts(
                    (currentReceipts) => [
                        ...currentReceipts,
                        savedReceipt,
                    ]
                );

                alert(
                    "Receipt saved successfully!"
                );
            } else {
                savedReceipt =
                    await updateReceipt(
                        receipt.id,
                        {
                            storeName:
                            receipt.storeName,
                            receiptDate:
                            receipt.receiptDate,
                            location:
                            receipt.location,
                            totalAmount:
                                receipt.totalAmount ??
                                0,
                            items: receipt.items.map(
                                (item) => ({
                                    name: item.name,
                                    quantity:
                                    item.quantity,
                                    price: item.price,
                                })
                            ),
                        },
                        user.id,
                        token
                    );

                setReceipts(
                    (currentReceipts) =>
                        currentReceipts.map(
                            (currentReceipt) =>
                                currentReceipt.id ===
                                savedReceipt.id
                                    ? savedReceipt
                                    : currentReceipt
                        )
                );

                alert(
                    "Receipt updated successfully!"
                );
            }

            setEditingReceipt(null);
        } catch (error) {
            console.error(
                "Error saving receipt:",
                error
            );

            alert(
                editMode === "ocr"
                    ? "Could not save the receipt. Please try again."
                    : "Could not update the receipt. Please try again."
            );
        } finally {
            setIsSaving(false);
        }

    };

    const filteredReceipts = receipts.filter((receipt) => {
        const query = searchQuery.trim().toLowerCase();

        const matchesSearch =
            !query ||
            receipt.storeName.toLowerCase().includes(query) ||
            receipt.items.some((item) =>
                item.name.toLowerCase().includes(query)
            );

        if (!matchesSearch) {
            return false;
        }

        if (dateFilter === "all") {
            return true;
        }

        if (!receipt.receiptDate) {
            return false;
        }

        const receiptDate = new Date(receipt.receiptDate);
        const now = new Date();

        if (Number.isNaN(receiptDate.getTime())) {
            return false;
        }

        if (dateFilter === "week") {
            const startOfWeek = new Date(now);
            const day = (now.getDay() + 6) % 7;
            startOfWeek.setDate(now.getDate() - day);
            startOfWeek.setHours(0, 0, 0, 0);

            return receiptDate >= startOfWeek && receiptDate <= now;
        }

        if (dateFilter === "month") {
            return (
                receiptDate.getMonth() === now.getMonth() &&
                receiptDate.getFullYear() === now.getFullYear()
            );
        }

        if (dateFilter === "year") {
            return receiptDate.getFullYear() === now.getFullYear();
        }

        return true;
    });


    return (
        <main className="min-h-full rounded-3xl bg-white px-6 py-8 shadow-sm sm:px-8">
            <div>
                <h1 className="mb-6 text-3xl font-bold tracking-tight text-gray-900">
                    Your Receipts
                </h1>

                <div className="mb-6">
                    <input
                        type="text"
                        value={searchQuery}
                        onChange={(event) => setSearchQuery(event.target.value)}
                        placeholder="Search by store or item, e.g. KIWI or egg..."
                        className="w-full rounded-xl border border-gray-300 px-4 py-3 text-sm outline-none transition focus:border-indigo-500 focus:ring-2 focus:ring-indigo-100"
                    />
                </div>


                <div className="mb-6">
                    <label
                        htmlFor="dateFilter"
                        className="mb-2 block text-sm font-medium text-gray-700"
                    >
                        Filter by date
                    </label>

                    <select
                        id="dateFilter"
                        value={dateFilter}
                        onChange={(event) => setDateFilter(event.target.value)}
                        className="w-full rounded-xl border border-gray-300 px-4 py-3 text-sm outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-100"
                    >
                        <option value="all">All receipts</option>
                        <option value="week">This week</option>
                        <option value="month">This month</option>
                        <option value="year">This year</option>
                    </select>
                </div>



                {isLoading ? (
                    <div className="rounded-xl bg-white p-8 text-center shadow-sm">
                        <p className="text-gray-500">
                            Loading receipts...
                        </p>
                    </div>
                ) : (
                    <ReceiptList
                        receipts={filteredReceipts}
                        onDelete={handleDeleteReceipt}
                        onEdit={handleEditReceipt}
                    />
                )}
            </div>

            {editingReceipt && (
                <EditReceiptModal
                    key={`edit-${editingReceipt.id}`}
                    receipt={editingReceipt}
                    isSaving={isSaving}
                    title={
                        editMode === "ocr"
                            ? "Review Receipt"
                            : "Edit Receipt"
                    }
                    confirmLabel={
                        editMode === "ocr"
                            ? "Confirm & Save"
                            : "Save Changes"
                    }
                    userId={user.id}
                    token={token}
                    onCancel={
                        handleCancelEdit
                    }
                    onConfirm={
                        handleConfirmReceipt
                    }
                />
            )}
        </main>
    );
}