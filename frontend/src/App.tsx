import { useState, useEffect } from "react";
import "./App.css";

interface User {
    id: number;
    email: string;
}

interface LoginResponse {
    id: number;
    email: string;
    token: string;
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
}

export default function App() {
    const [email, setEmail] = useState("");
    const [password, setPassword] = useState("");
    const [confirmPassword, setConfirmPassword] = useState("");

    const [user, setUser] = useState<User | null>(null);
    const [token, setToken] = useState<string | null>(null);
    const [receipts, setReceipts] = useState<Receipt[]>([]);
    const [selectedReceiptId, setSelectedReceiptId] = useState<number | null>(
        null
    );

    const [isRegistering, setIsRegistering] = useState(false);

    const [storeName, setStoreName] = useState("");
    const [totalAmount, setTotalAmount] = useState("");
    const [selectedFile, setSelectedFile] = useState<File | null>(null);
    const [isUploading, setIsUploading] = useState(false);

    /*
     * Fetch receipts when a user logs in
     */
    useEffect(() => {
        if (!user || !token) {
            setReceipts([]);
            return;
        }

        const fetchReceipts = async () => {
            try {
                const res = await fetch(
                    `http://localhost:8080/api/users/${user.id}/receipts`,
                    {
                        headers: {
                            Authorization: `Bearer ${token}`,
                        },
                    }
                );

                if (!res.ok) {
                    const errorText = await res.text();

                    throw new Error(
                        `Failed to fetch receipts: ${res.status} ${errorText}`
                    );
                }

                const data: Receipt[] = await res.json();

                setReceipts(data);
            } catch (err) {
                console.error("Error fetching receipts:", err);
                setReceipts([]);
            }
        };

        fetchReceipts();
    }, [user, token]);

    /*
     * Login
     */
    const handleLogin = async (e: React.FormEvent) => {
        e.preventDefault();

        try {
            const res = await fetch("http://localhost:8080/api/auth/login", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json",
                },
                body: JSON.stringify({
                    email,
                    password,
                }),
            });

            if (!res.ok) {
                const errorText = await res.text();

                console.error(
                    "Login backend error:",
                    errorText
                );

                if (res.status === 401) {
                    alert("Invalid email or password.");
                } else {
                    alert(
                        `Login failed: ${res.status} ${errorText}`
                    );
                }

                return;
            }

            const data: LoginResponse = await res.json();

            setUser({
                id: data.id,
                email: data.email,
            });

            setToken(data.token);

            setPassword("");
        } catch (err) {
            console.error("Login error:", err);
            alert("Login failed. Is the backend running?");
        }
    };

    /*
     * Registration
     */
    const handleRegister = async (e: React.FormEvent) => {
        e.preventDefault();

        if (password !== confirmPassword) {
            alert("Passwords do not match.");
            return;
        }

        try {
            const res = await fetch("http://localhost:8080/api/users", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json",
                },
                body: JSON.stringify({
                    email,
                    password,
                }),
            });

            if (!res.ok) {
                const errorText = await res.text();

                console.error(
                    "Registration backend error:",
                    errorText
                );

                if (res.status === 409) {
                    alert(
                        "An account with this email already exists."
                    );
                } else {
                    alert(
                        `Registration failed: ${res.status} ${errorText}`
                    );
                }

                return;
            }

            // After successful registration, log them in to get a token
            const loginRes = await fetch("http://localhost:8080/api/auth/login", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json",
                },
                body: JSON.stringify({
                    email,
                    password,
                }),
            });

            if (loginRes.ok) {
                const loginData: LoginResponse = await loginRes.json();
                setUser({ id: loginData.id, email: loginData.email });
                setToken(loginData.token);
            }

            setPassword("");
            setConfirmPassword("");
        } catch (err) {
            console.error("Registration error:", err);
            alert("Registration failed. Is the backend running?");
        }
    };

    /*
     * Decide whether the form is login or registration
     */
    const handleSubmit = (e: React.FormEvent) => {
        if (isRegistering) {
            handleRegister(e);
        } else {
            handleLogin(e);
        }
    };

    /*
     * Handle file selection
     */
    const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
        if (e.target.files && e.target.files[0]) {
            setSelectedFile(e.target.files[0]);
        }
    };

    /*
     * Upload receipt image with OCR
     */
    const handleImageUpload = async (e: React.FormEvent) => {
        e.preventDefault();

        if (!user || !token || !selectedFile) {
            alert("Please select an image file.");
            return;
        }

        setIsUploading(true);

        try {
            const formData = new FormData();
            formData.append("image", selectedFile);
            formData.append("userId", user.id.toString());

            const res = await fetch("http://localhost:8080/api/receipts/ocr", {
                method: "POST",
                headers: {
                    Authorization: `Bearer ${token}`,
                },
                body: formData,
            });

            if (!res.ok) {
                const errorText = await res.text();
                console.error("OCR upload error:", errorText);
                throw new Error(
                    `Failed to process receipt: ${res.status} ${errorText}`
                );
            }

            const newReceipt: Receipt = await res.json();

            setReceipts((currentReceipts) => [
                ...currentReceipts,
                newReceipt,
            ]);

            setSelectedFile(null);

            // Reset the file input
            const fileInput = document.getElementById("file-input") as HTMLInputElement;
            if (fileInput) {
                fileInput.value = "";
            }

            alert("Receipt processed successfully!");
        } catch (err) {
            console.error("Image upload error:", err);

            if (err instanceof Error) {
                alert(err.message);
            } else {
                alert("Failed to upload receipt image.");
            }
        } finally {
            setIsUploading(false);
        }
    };

    /*
     * Manual receipt entry
     */
    const handleManualEntry = async (e: React.FormEvent) => {
        e.preventDefault();

        if (!user || !token) return;

        const payload = {
            storeName,
            receiptDate: new Date().toISOString().split("T")[0],
            totalAmount: parseFloat(totalAmount),
        };

        try {
            const res = await fetch("http://localhost:8080/api/receipts", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json",
                    Authorization: `Bearer ${token}`,
                },
                body: JSON.stringify(payload),
            });

            if (!res.ok) {
                const errorText = await res.text();

                console.error(
                    "Receipt backend error:",
                    errorText
                );

                throw new Error(
                    `Failed to create receipt: ${res.status} ${errorText}`
                );
            }

            const newReceipt: Receipt = await res.json();

            setReceipts((currentReceipts) => [
                ...currentReceipts,
                newReceipt,
            ]);

            setStoreName("");
            setTotalAmount("");
        } catch (err) {
            console.error("Manual entry error:", err);

            if (err instanceof Error) {
                alert(err.message);
            } else {
                alert("Failed to create receipt.");
            }
        }
    };

    /*
     * Logout
     */
    const handleLogout = () => {
        setUser(null);
        setToken(null);
        setEmail("");
        setPassword("");
        setConfirmPassword("");
        setReceipts([]);
        setSelectedReceiptId(null);
    };

    /*
     * Expand / collapse receipt
     */
    const handleReceiptClick = (receiptId: number) => {
        setSelectedReceiptId((currentId) =>
            currentId === receiptId ? null : receiptId
        );
    };

    /*
     * Format date from YYYY-MM-DD to DD.MM.YYYY
     */
    const formatDate = (date: string | null) => {
        if (!date) {
            return "Unknown date";
        }

        const [year, month, day] = date.split("-");

        return `${day}.${month}.${year}`;
    };

    /*
     * LOGIN / REGISTER PAGE
     */
    if (!user) {
        return (
            <div className="container">
                <h1>Kvitt</h1>

                <h2>
                    {isRegistering
                        ? "Create Account"
                        : "Login"}
                </h2>

                <form onSubmit={handleSubmit}>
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
                        value={password}
                        required
                        onChange={(e) => setPassword(e.target.value)}
                    />

                    {isRegistering && (
                        <input
                            type="password"
                            placeholder="Confirm Password"
                            value={confirmPassword}
                            required
                            onChange={(e) =>
                                setConfirmPassword(e.target.value)
                            }
                        />
                    )}

                    <button type="submit">
                        {isRegistering
                            ? "Create Account"
                            : "Sign In"}
                    </button>
                </form>

                <button
                    type="button"
                    onClick={() => {
                        setIsRegistering(!isRegistering);
                        setPassword("");
                        setConfirmPassword("");
                    }}
                >
                    {isRegistering
                        ? "Already have an account? Sign In"
                        : "Don't have an account? Register"}
                </button>

                <div className="info-box">
                    <p>
                        {isRegistering
                            ? "Create an account to start tracking your spending."
                            : "Sign in to view your receipts and track your spending."}
                    </p>
                </div>
            </div>
        );
    }

    /*
     * LOGGED-IN PAGE
     */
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

            <h2>Add Receipt</h2>

            {/* Upload Receipt Image */}
            <div style={{ marginBottom: "30px" }}>
                <h3>📷 Upload Receipt Image</h3>
                <form onSubmit={handleImageUpload}>
                    <input
                        id="file-input"
                        type="file"
                        accept="image/*"
                        onChange={handleFileChange}
                        disabled={isUploading}
                    />
                    <button
                        type="submit"
                        disabled={!selectedFile || isUploading}
                    >
                        {isUploading ? "Processing..." : "Upload & Process"}
                    </button>
                </form>
                {selectedFile && (
                    <p style={{ fontSize: "14px", color: "#666" }}>
                        Selected: {selectedFile.name}
                    </p>
                )}
            </div>

            {/* Manual Entry */}
            <div style={{ marginBottom: "30px" }}>
                <h3>✏️ Or Enter Manually</h3>
                <form onSubmit={handleManualEntry}>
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
            </div>

            <hr />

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

                                    {formatDate(
                                        receipt.receiptDate
                                    )}

                                    <span
                                        style={{
                                            float: "right",
                                        }}
                                    >
                                        {isSelected
                                            ? "▲"
                                            : "▼"}
                                    </span>
                                </button>

                                {isSelected && (
                                    <div
                                        style={{
                                            padding: "15px",
                                            borderTop:
                                                "1px solid #ddd",
                                            color: "#08060d",
                                        }}
                                    >
                                        <h3>Items</h3>

                                        {receipt.items &&
                                        receipt.items.length > 0 ? (
                                            <ul>
                                                {receipt.items.map(
                                                    (item) => (
                                                        <li
                                                            key={
                                                                item.id
                                                            }
                                                        >
                                                            <strong>
                                                                {
                                                                    item.name
                                                                }
                                                            </strong>

                                                            {" — "}

                                                            {
                                                                item.quantity
                                                            }{" "}
                                                            ×{" "}

                                                            {item.price.toFixed(
                                                                2
                                                            )}{" "}
                                                            kr
                                                        </li>
                                                    )
                                                )}
                                            </ul>
                                        ) : (
                                            <p>
                                                No items found for
                                                this receipt.
                                            </p>
                                        )}

                                        {receipt.totalAmount !==
                                            null && (
                                                <p>
                                                    <strong>
                                                        Total:{" "}
                                                        {receipt.totalAmount.toFixed(
                                                            2
                                                        )}{" "}
                                                        kr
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