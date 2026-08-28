import { useState, useEffect } from "react";
import "./App.css";

interface User {
    id: number;
    email: string;
}

interface ReceiptItem {
    id: number;
    name: string;
    price: number;
    quantity: number;
}

interface Receipt {
    id: number;
    storeName: string;
    receiptDate: string | null;
    totalAmount: number | null;
    items: ReceiptItem[];
    user: { id: number };
}

export default function App() {
    const [email, setEmail] = useState("");
    const [user, setUser] = useState<User | null>(null);
    const [receipts, setReceipts] = useState<Receipt[]>([]);
    const [selectedReceiptId, setSelectedReceiptId] = useState<number | null>(null);

    const [storeName, setStoreName] = useState("");
    const [totalAmount, setTotalAmount] = useState("");

    useEffect(() => {
        if (!user) {
            setReceipts([]);
            return;
        }

        const fetchReceipts = async () => {
            try {
                const res = await fetch(
                    `http://localhost:8080/api/users/${user.id}/receipts`
                );

                if (!res.ok) {
                    throw new Error(`Failed to fetch receipts: ${res.status}`);
                }

                const data: Receipt[] = await res.json();

                setReceipts(data);
            } catch (err) {
                console.error("Error fetching receipts:", err);
                setReceipts([]);
            }
        };

        fetchReceipts();
    }, [user]);

    const handleLogin = async (e: React.FormEvent) => {
        e.preventDefault();

        try {
            const res = await fetch(
                `http://localhost:8080/api/users/email/${encodeURIComponent(email)}`
            );

            if (!res.ok) {
                if (res.status === 404) {
                    alert("User not found.");
                } else {
                    alert("Login failed.");
                }

                return;
            }

            const data: User = await res.json();

            setUser(data);
        } catch (err) {
            console.error("Login error:", err);
            alert("Login failed. Is the backend running?");
        }
    };

    const handleUpload = async (e: React.FormEvent) => {
        e.preventDefault();

        if (!user) return;

        const payload = {
            storeName,
            receiptDate: new Date().toISOString().split("T")[0],
            totalAmount: parseFloat(totalAmount),
            user: {
                id: user.id,
            },
        };

        try {
            const res = await fetch("http://localhost:8080/api/receipts", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json",
                },
                body: JSON.stringify(payload),
            });

            if (!res.ok) {
                throw new Error(`Failed to create receipt: ${res.status}`);
            }

            const newReceipt: Receipt = await res.json();

            setReceipts((currentReceipts) => [
                ...currentReceipts,
                newReceipt,
            ]);

            setStoreName("");
            setTotalAmount("");
        } catch (err) {
            console.error("Upload error:", err);
            alert("Failed to upload receipt.");
        }
    };

    const handleLogout = () => {
        setUser(null);
        setEmail("");
        setReceipts([]);
        setSelectedReceiptId(null);
    };

    const handleReceiptClick = (receiptId: number) => {
        setSelectedReceiptId((currentId) =>
            currentId === receiptId ? null : receiptId
        );
    };

    const formatDate = (date: string | null) => {
        if (!date) {
            return "Unknown date";
        }

        const [year, month, day] = date.split("-");

        return `${day}.${month}.${year}`;
    };

    if (!user) {
        return (
            <div className="container">
                <h1>Kvitt</h1>

                <h2>Login</h2>

                <form onSubmit={handleLogin}>
                    <input
                        type="email"
                        placeholder="Email"
                        value={email}
                        required
                        onChange={(e) => setEmail(e.target.value)}
                    />

                    <input
                        type="password"
                        placeholder="Password"
                    />

                    <button type="submit">
                        Sign In
                    </button>
                </form>

                <div className="info-box">
                    <p>
                        Sign in to view your receipts and track your spending.
                    </p>
                </div>
            </div>
        );
    }

    return (
        <div className="container">
            <h1>Kvitt</h1>

            <p>
                Welcome, <strong>{user.email}</strong>
            </p>

            <button onClick={handleLogout}>
                Logout
            </button>

            <hr />

            <h2>Add New Receipt</h2>

            <form onSubmit={handleUpload}>
                <input
                    type="text"
                    placeholder="Store Name (e.g. KIWI)"
                    value={storeName}
                    required
                    onChange={(e) => setStoreName(e.target.value)}
                />

                <input
                    type="number"
                    step="0.01"
                    placeholder="Total Amount"
                    value={totalAmount}
                    required
                    onChange={(e) => setTotalAmount(e.target.value)}
                />

                <button type="submit">
                    Save Receipt
                </button>
            </form>

            <h2>Your Receipts</h2>

            {receipts.length === 0 ? (
                <p>No receipts found.</p>
            ) : (
                <div>
                    {receipts.map((receipt) => {
                        const isSelected =
                            selectedReceiptId === receipt.id;

                        return (
                            <div
                                key={receipt.id}
                                style={{
                                    border: "1px solid #ddd",
                                    borderRadius: "8px",
                                    marginBottom: "10px",
                                    overflow: "hidden",
                                }}
                            >
                                <button
                                    onClick={() =>
                                        handleReceiptClick(receipt.id)
                                    }
                                    style={{
                                        width: "100%",
                                        padding: "15px",
                                        textAlign: "left",
                                        background: "none",
                                        border: "none",
                                        cursor: "pointer",
                                        color: "#08060d",
                                    }}
                                >
                                    <strong>
                                        {receipt.storeName}
                                    </strong>

                                    {" — "}

                                    {formatDate(receipt.receiptDate)}

                                    <span
                                        style={{
                                            float: "right",
                                        }}
                                    >
                                        {isSelected ? "▲" : "▼"}
                                    </span>
                                </button>

                                {isSelected && (
                                    <div
                                        style={{
                                            padding: "15px",
                                            borderTop: "1px solid #ddd",
                                            color: "#08060d",
                                        }}
                                    >
                                        <h3>Items</h3>

                                        {receipt.items &&
                                        receipt.items.length > 0 ? (
                                            <ul>
                                                {receipt.items.map((item) => (
                                                    <li key={item.id}>
                                                        <strong>
                                                            {item.name}
                                                        </strong>

                                                        {" — "}

                                                        {item.quantity} ×{" "}

                                                        {item.price.toFixed(2)} kr
                                                    </li>
                                                ))}
                                            </ul>
                                        ) : (
                                            <p>
                                                No items found for this receipt.
                                            </p>
                                        )}

                                        {receipt.totalAmount !== null && (
                                            <p>
                                                <strong>
                                                    Total:{" "}
                                                    {receipt.totalAmount.toFixed(2)} kr
                                                </strong>
                                            </p>
                                        )}
                                    </div>
                                )}
                            </div>
                        );
                    })}
                </div>
            )}
        </div>
    );
}