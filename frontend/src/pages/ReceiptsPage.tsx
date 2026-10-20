import { useEffect, useState } from "react";

import {
    getReceipts,
    createReceipt,
    updateReceipt,
    deleteReceipt,
} from "../services/receiptService";
import { onReceiptCreated } from "../utils/receiptEvents";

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
    const [receipts, setReceipts] =
        useState<Receipt[]>([]);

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

    // Receipts verified from a notification are saved outside this page
    useEffect(
        () =>
            onReceiptCreated((receipt) => {
                setReceipts((currentReceipts) => [
                    ...currentReceipts,
                    receipt,
                ]);
            }),
        []
    );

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

    return (
        <main className="min-h-full rounded-3xl bg-white px-6 py-8 shadow-sm sm:px-8">
            <div>
                <h1 className="mb-6 text-3xl font-bold tracking-tight text-gray-900">
                    Your Receipts
                </h1>

                {isLoading ? (
                    <div className="rounded-xl bg-white p-8 text-center shadow-sm">
                        <p className="text-gray-500">
                            Loading receipts...
                        </p>
                    </div>
                ) : (
                    <ReceiptList
                        receipts={receipts}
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