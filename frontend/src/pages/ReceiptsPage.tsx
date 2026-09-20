import { useEffect, useState } from "react";

import {
    getReceipts,
    deleteReceipt,
} from "../services/receiptService";

import type { User } from "../types/auth";
import type { Receipt } from "../types/receipt";

import ReceiptList from "../components/receipts/ReceiptList";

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
                        onDelete={
                            handleDeleteReceipt
                        }
                    />
                )}
            </div>
        </main>
    );
}