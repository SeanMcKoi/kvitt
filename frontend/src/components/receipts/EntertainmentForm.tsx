
import { useState } from "react";
import { createReceipt } from "../../services/receiptService";
import type { Receipt } from "../../types/receipt";

interface EntertainmentFormProps {
    userId: number;
    token: string;
    onReceiptAdded: (receipt: Receipt) => void;
}

export default function EntertainmentForm({
                                              userId,
                                              token,
                                              onReceiptAdded,
                                          }: EntertainmentFormProps) {
    const [description, setDescription] = useState("");
    const [amount, setAmount] = useState("");
    const [date, setDate] = useState(
        new Date().toISOString().split("T")[0]
    );
    const [isSaving, setIsSaving] = useState(false);

    const handleSubmit = async (
        event: React.FormEvent<HTMLFormElement>
    ) => {
        event.preventDefault();

        const parsedAmount = Number(amount);

        if (
            !description.trim() ||
            !Number.isFinite(parsedAmount) ||
            parsedAmount <= 0 ||
            !date
        ) {
            alert("Please enter a description, a valid amount and a date.");
            return;
        }

        setIsSaving(true);

        try {
            const receipt = await createReceipt(
                description.trim(),
                parsedAmount,
                [
                    {
                        name: description.trim(),
                        quantity: 1,
                        price: parsedAmount,
                        category: "Entertainment",
                    },
                ],
                userId,
                token,
                date
            );

            onReceiptAdded(receipt);
            setDescription("");
            setAmount("");
            setDate(new Date().toISOString().split("T")[0]);
        } catch (error) {
            console.error("Error saving entertainment:", error);
            alert("Could not save the entertainment expense.");
        } finally {
            setIsSaving(false);
        }
    };

    return (
        <section className="mb-6 rounded-xl border border-gray-200 p-5">
            <h3 className="mb-4 text-lg font-semibold text-gray-900">
                Add Entertainment
            </h3>

            <form onSubmit={handleSubmit} className="space-y-4">
                <div>
                    <label
                        htmlFor="entertainment-description"
                        className="mb-1 block text-sm font-medium text-gray-700"
                    >
                        Description
                    </label>
                    <input
                        id="entertainment-description"
                        type="text"
                        value={description}
                        onChange={(event) =>
                            setDescription(event.target.value)
                        }
                        placeholder="e.g. Cinema"
                        required
                        className="w-full rounded-lg border border-gray-300 px-3 py-2"
                    />
                </div>

                <div>
                    <label
                        htmlFor="entertainment-amount"
                        className="mb-1 block text-sm font-medium text-gray-700"
                    >
                        Amount (kr)
                    </label>
                    <input
                        id="entertainment-amount"
                        type="number"
                        min="0.01"
                        step="0.01"
                        value={amount}
                        onChange={(event) => setAmount(event.target.value)}
                        placeholder="250"
                        required
                        className="w-full rounded-lg border border-gray-300 px-3 py-2"
                    />
                </div>

                <div>
                    <label
                        htmlFor="entertainment-date"
                        className="mb-1 block text-sm font-medium text-gray-700"
                    >
                        Date
                    </label>
                    <input
                        id="entertainment-date"
                        type="date"
                        value={date}
                        onChange={(event) => setDate(event.target.value)}
                        required
                        className="w-full rounded-lg border border-gray-300 px-3 py-2"
                    />
                </div>

                <button
                    type="submit"
                    disabled={isSaving}
                    className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-medium text-white transition hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-50"
                >
                    {isSaving ? "Saving..." : "Add Entertainment"}
                </button>
            </form>
        </section>
    );
}
