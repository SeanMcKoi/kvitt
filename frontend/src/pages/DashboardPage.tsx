import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";

import {
    getReceipts,
} from "../services/receiptService";

import type { User } from "../types/auth";
import type { Receipt } from "../types/receipt";

import ReceiptUpload from "../components/receipts/ReceiptUpload";
import ManualReceiptForm from "../components/receipts/ManualReceiptForm";
import ReceiptList from "../components/receipts/ReceiptList";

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

    const handleReceiptAdded = (
        receipt: Receipt
    ) => {
        setReceipts(
            (currentReceipts) => [
                ...currentReceipts,
                receipt,
            ]
        );
    };

    const handleLogout = () => {
        onLogout();
        navigate("/login");
    };

    return (
        <main className="min-h-screen bg-gray-50">
            <div className="mx-auto max-w-6xl px-6 py-8">
                <header className="mb-8 flex items-center justify-between">
                    <div>
                        <h1 className="text-3xl font-bold tracking-tight text-gray-900">
                            Dashboard
                        </h1>

                        <p className="mt-1 text-gray-500">
                            Welcome back,{" "}
                            {user.email}
                        </p>
                    </div>

                    <button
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
                        onReceiptAdded={
                            handleReceiptAdded
                        }
                    />

                    <ManualReceiptForm
                        token={token}
                        onReceiptAdded={
                            handleReceiptAdded
                        }
                    />
                </section>

                <section>
                    <div className="mb-4 flex items-center justify-between">
                        <h2 className="text-xl font-semibold text-gray-900">
                            Your Receipts
                        </h2>

                        <button
                            onClick={() =>
                                navigate(
                                    "/receipts"
                                )
                            }
                            className="text-sm font-medium text-indigo-600 hover:text-indigo-700"
                        >
                            View all
                        </button>
                    </div>

                    {isLoading ? (
                        <div className="rounded-xl bg-white p-8 text-center shadow-sm">
                            <p className="text-gray-500">
                                Loading receipts...
                            </p>
                        </div>
                    ) : (
                        <ReceiptList
                            receipts={receipts}
                        />
                    )}
                </section>
            </div>
        </main>
    );
}