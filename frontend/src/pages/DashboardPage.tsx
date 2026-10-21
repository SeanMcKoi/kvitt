import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";

import {
    getReceipts,
    createReceipt,
    updateReceipt,
    deleteReceipt,
} from "../services/receiptService";

import type { User } from "../types/auth";
import type { Receipt } from "../types/receipt";

import ReceiptUpload from "../components/receipts/ReceiptUpload";
import ManualReceiptForm from "../components/receipts/ManualReceiptForm";
import ReceiptList from "../components/receipts/ReceiptList";
import EditReceiptModal from "../components/receipts/EditReceiptModal";
import EntertainmentForm from "../components/receipts/EntertainmentForm";

interface DashboardPageProps {
    user: User;
    token: string;
    onLogout: () => void;
}

export default function DashboardPage({
                                          user,
                                          token,
                                          onLogout,
                                      }: DashboardPageProps) {
    const navigate = useNavigate();

    const [receipts, setReceipts] = useState<Receipt[]>([]);
    const [isLoading, setIsLoading] = useState(true);

    const [ocrReceipt, setOcrReceipt] = useState<Receipt | null>(null);
    const [isSavingOcrReceipt, setIsSavingOcrReceipt] = useState(false);

    const [editingReceipt, setEditingReceipt] =
        useState<Receipt | null>(null);
    const [isSavingEdit, setIsSavingEdit] = useState(false);

    useEffect(() => {
        async function fetchReceipts() {
            try {
                const data = await getReceipts(user.id, token);
                setReceipts(data);
            } catch (error) {
                console.error("Error fetching receipts:", error);
                setReceipts([]);
            } finally {
                setIsLoading(false);
            }
        }

        fetchReceipts();
    }, [user.id, token]);

    const handleReceiptAdded = (receipt: Receipt) => {
        setReceipts((currentReceipts) => [
            ...currentReceipts,
            receipt,
        ]);
    };

    const handleReceiptProcessed = (receipt: Receipt) => {
        setOcrReceipt(receipt);
    };

    const handleCancelOcrReceipt = () => {
        setOcrReceipt(null);
    };

    const handleConfirmOcrReceipt = async (receipt: Receipt) => {
        setIsSavingOcrReceipt(true);

        try {
            const savedReceipt = await createReceipt(
                receipt.storeName,
                receipt.totalAmount ?? 0,
                receipt.items.map((item) => ({
                    name: item.name,
                    quantity: item.quantity,
                    price: item.price,
                })),
                user.id,
                token,
                receipt.receiptDate,
                receipt.location
            );

            setReceipts((currentReceipts) => [
                ...currentReceipts,
                savedReceipt,
            ]);

            setOcrReceipt(null);

            alert("Receipt saved successfully!");
        } catch (error) {
            console.error("Error saving OCR receipt:", error);

            alert(
                "Could not save the receipt. Please try again."
            );
        } finally {
            setIsSavingOcrReceipt(false);
        }
    };

    const handleEditReceipt = (receipt: Receipt) => {
        setEditingReceipt(receipt);
    };

    const handleCancelEdit = () => {
        setEditingReceipt(null);
    };

    const handleConfirmEdit = async (receipt: Receipt) => {
        setIsSavingEdit(true);

        try {
            const updatedReceipt = await updateReceipt(
                receipt.id,
                {
                    storeName: receipt.storeName,
                    receiptDate: receipt.receiptDate,
                    location: receipt.location,
                    totalAmount: receipt.totalAmount ?? 0,
                    items: receipt.items.map((item) => ({
                        name: item.name,
                        quantity: item.quantity,
                        price: item.price,
                    })),
                },
                user.id,
                token
            );

            setReceipts((currentReceipts) =>
                currentReceipts.map((currentReceipt) =>
                    currentReceipt.id === updatedReceipt.id
                        ? updatedReceipt
                        : currentReceipt
                )
            );

            setEditingReceipt(null);

            alert("Receipt updated successfully!");
        } catch (error) {
            console.error("Error updating receipt:", error);

            alert(
                "Could not update the receipt. Please try again."
            );
        } finally {
            setIsSavingEdit(false);
        }
    };

    const handleDeleteReceipt = async (receiptId: number) => {
        try {
            await deleteReceipt(
                receiptId,
                user.id,
                token
            );

            setReceipts((currentReceipts) =>
                currentReceipts.filter(
                    (receipt) => receipt.id !== receiptId
                )
            );
        } catch (error) {
            console.error("Error deleting receipt:", error);

            alert(
                "Could not delete the receipt. Please try again."
            );
        }
    };

    const handleLogout = () => {
        onLogout();
        navigate("/login");
    };

    const latestReceipts = [...receipts]
        .sort((a, b) => {
            const dateA = a.receiptDate
                ? new Date(a.receiptDate).getTime()
                : 0;
            const dateB = b.receiptDate
                ? new Date(b.receiptDate).getTime()
                : 0;

            return dateB - dateA;
        })
        .slice(0, 5);

    return (
        <main className="min-h-full rounded-3xl bg-white px-6 py-8 shadow-sm sm:px-8">
            <header className="mb-8 flex items-center justify-between">
                <div>
                    <h1 className="text-3xl font-bold tracking-tight text-gray-900">
                        Dashboard
                    </h1>

                    <p className="mt-1 text-gray-500">
                        Welcome back, {user.email}
                    </p>
                </div>

                <button
                    type="button"
                    onClick={handleLogout}
                    className="rounded-lg border border-gray-200 bg-white px-4 py-2 text-sm font-medium text-gray-700 transition hover:bg-gray-50"
                >
                    Logout
                </button>
            </header>

            <section className="mb-8">
                <h2 className="mb-4 text-xl font-semibold text-gray-900">
                    Add Receipt
                </h2>

                <ReceiptUpload
                    userId={user.id}
                    token={token}
                    onReceiptProcessed={handleReceiptProcessed}
                />

                <ManualReceiptForm
                    userId={user.id}
                    token={token}
                    onReceiptAdded={handleReceiptAdded}
                />
            </section>
            <EntertainmentForm
                userId={user.id}
                token={token}
                onReceiptAdded={handleReceiptAdded}
            />

            <section>
                <div className="mb-4 flex items-center justify-between">
                    <h2 className="text-xl font-semibold text-gray-900">
                        Your Receipts
                    </h2>

                    <button
                        type="button"
                        onClick={() => navigate("/receipts")}
                        className="text-sm font-medium text-indigo-600 transition hover:text-indigo-700"
                    >
                        View all
                    </button>
                </div>

                {isLoading ? (
                    <div className="rounded-xl bg-gray-50 p-8 text-center">
                        <p className="text-gray-500">
                            Loading receipts...
                        </p>
                    </div>
                ) : (
                    <ReceiptList
                        receipts={latestReceipts}
                        onDelete={handleDeleteReceipt}
                        onEdit={handleEditReceipt}
                    />
                )}
            </section>

            {ocrReceipt && (
                <EditReceiptModal
                    key={`ocr-${ocrReceipt.id}-${ocrReceipt.storeName}-${ocrReceipt.receiptDate ?? ""}`}
                    receipt={ocrReceipt}
                    isSaving={isSavingOcrReceipt}
                    title="Review Receipt"
                    confirmLabel="Confirm & Save"
                    userId={user.id}
                    token={token}
                    onCancel={handleCancelOcrReceipt}
                    onConfirm={handleConfirmOcrReceipt}
                />
            )}

            {editingReceipt && (
                <EditReceiptModal
                    key={`edit-${editingReceipt.id}`}
                    receipt={editingReceipt}
                    isSaving={isSavingEdit}
                    title="Edit Receipt"
                    confirmLabel="Save Changes"
                    userId={user.id}
                    token={token}
                    onCancel={handleCancelEdit}
                    onConfirm={handleConfirmEdit}
                />
            )}
        </main>
    );
}