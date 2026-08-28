import { useState, useEffect } from "react";

interface User {
    id: number;
    email: string;
}

interface Receipt {
    id?: number;
    storeName: string;
    receiptDate: string;
    totalAmount: number;
    user: { id: number };
}

export default function App() {
    const [email, setEmail] = useState("");
    const [user, setUser] = useState<User | null>(null);
    const [receipts, setReceipts] = useState<Receipt[]>([]);
    const [storeName, setStoreName] = useState("");
    const [totalAmount, setTotalAmount] = useState("");

    // Fetch receipts when a user successfully "logs in"
    useEffect(() => {
        if (user) {
            // Query the user sub-resource instead of the global catalog
            fetch(`http://localhost:8080/api/users/${user.id}/receipts`)
                .then((res) => res.json())
                .then((data) => setReceipts(data))
                .catch((err) => console.error("Error fetching receipts:", err));
        }
    }, [user]);


    // Mock login: Looks up or creates a user ID by email
    const handleLogin = async (e: React.FormEvent) => {
        e.preventDefault();
        try {
            const res = await fetch("http://localhost:8080/api/users", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ email }),
            });
            const data = await res.json();
            setUser(data);
        } catch (err) {
            alert("Login failed. Is the backend container running?");
        }
    };

    // Submit a new receipt linked to the logged-in user's ID
    const handleUpload = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!user) return;

        const payload: Receipt = {
            storeName,
            receiptDate: new Date().toISOString().split("T")[0], // YYYY-MM-DD
            totalAmount: parseFloat(totalAmount),
            user: { id: user.id },
        };

        try {
            const res = await fetch("http://localhost:8080/api/receipts", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(payload),
            });
            const newReceipt = await res.json();
            setReceipts([...receipts, newReceipt]);
            setStoreName("");
            setTotalAmount("");
        } catch (err) {
            alert("Failed to upload receipt.");
        }
    };

    if (!user) {
        return (
            <div style={{ padding: "40px", fontFamily: "sans-serif", maxWidth: "300px", margin: "auto" }}>
                <h2>Kvitt Login</h2>
                <form onSubmit={handleLogin}>
                    <input
                        type="email" placeholder="Email" value={email} required
                        onChange={(e) => setEmail(e.target.value)}
                        style={{ width: "100%", padding: "8px", marginBottom: "10px" }}
                    />
                    <input
                        type="password" placeholder="Password (Any)"
                        style={{ width: "100%", padding: "8px", marginBottom: "10px" }}
                    />
                    <button type="submit" style={{ width: "100%", padding: "10px" }}>Sign In / Register</button>
                </form>
            </div>
        );
    }

    return (
        <div style={{ padding: "20px", fontFamily: "sans-serif", maxWidth: "600px", margin: "auto" }}>
            <h2>Welcome, {user.email} (ID: {user.id})</h2>
            <button onClick={() => setUser(null)}>Logout</button>

            <hr />

            <h3>Add New Receipt</h3>
            <form onSubmit={handleUpload} style={{ display: "flex", gap: "10px", marginBottom: "20px" }}>
                <input
                    type="text" placeholder="Store Name (e.g. KIWI)" value={storeName} required
                    onChange={(e) => setStoreName(e.target.value)}
                />
                <input
                    type="number" step="0.01" placeholder="Total Amount" value={totalAmount} required
                    onChange={(e) => setTotalAmount(e.target.value)}
                />
                <button type="submit">Save Receipt</button>
            </form>

            <h3>Your Receipts</h3>
            <ul>
                {receipts.map((r, i) => (
                    <li key={i}>
                        <strong>{r.storeName}</strong> - {r.totalAmount} kr ({r.receiptDate})
                    </li>
                ))}
            </ul>
        </div>
    );
}
