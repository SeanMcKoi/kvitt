import { useState } from "react";
import {
    login,
    register,
} from "../../services/authService";
import type { User } from "../../types/auth";

interface LoginFormProps {
    onLogin: (
        user: User,
        token: string
    ) => void;
}

export default function LoginForm({
                                      onLogin,
                                  }: LoginFormProps) {
    const [email, setEmail] = useState("");
    const [password, setPassword] =
        useState("");
    const [confirmPassword, setConfirmPassword] =
        useState("");

    const [isRegistering, setIsRegistering] =
        useState(false);

    const [isLoading, setIsLoading] =
        useState(false);

    const handleSubmit = async (
        event: React.FormEvent
    ) => {
        event.preventDefault();

        if (
            isRegistering &&
            password !== confirmPassword
        ) {
            alert("Passwords do not match.");
            return;
        }

        setIsLoading(true);

        try {
            if (isRegistering) {
                await register(
                    email,
                    password
                );
            }

            const data = await login(
                email,
                password
            );

            onLogin(
                {
                    id: data.id,
                    email: data.email,
                },
                data.token
            );

            setPassword("");
            setConfirmPassword("");
        } catch (error) {
            console.error(error);

            if (error instanceof Error) {
                alert(error.message);
            } else {
                alert(
                    "Something went wrong."
                );
            }
        } finally {
            setIsLoading(false);
        }
    };

    const toggleMode = () => {
        setIsRegistering(
            (current) => !current
        );

        setPassword("");
        setConfirmPassword("");
    };

    return (
        <div>
            <div className="mb-8 text-center">
                <h1 className="mb-2 text-4xl font-bold tracking-tight text-gray-900">
                    Kvitt
                </h1>

                <h2 className="text-xl font-semibold text-gray-700">
                    {isRegistering
                        ? "Create Account"
                        : "Welcome back"}
                </h2>

                <p className="mt-2 text-sm text-gray-500">
                    {isRegistering
                        ? "Create an account to start tracking your spending."
                        : "Sign in to view your receipts and track your spending."}
                </p>
            </div>

            <form
                onSubmit={handleSubmit}
                className="space-y-4"
            >
                <div>
                    <label
                        htmlFor="email"
                        className="mb-1.5 block text-sm font-medium text-gray-700"
                    >
                        Email
                    </label>

                    <input
                        id="email"
                        type="email"
                        placeholder="you@example.com"
                        value={email}
                        required
                        disabled={isLoading}
                        onChange={(event) =>
                            setEmail(
                                event.target.value
                            )
                        }
                        className="w-full rounded-lg border border-gray-300 px-4 py-3 text-gray-900 outline-none transition focus:border-indigo-500 focus:ring-2 focus:ring-indigo-500/20 disabled:bg-gray-100"
                    />
                </div>

                <div>
                    <label
                        htmlFor="password"
                        className="mb-1.5 block text-sm font-medium text-gray-700"
                    >
                        Password
                    </label>

                    <input
                        id="password"
                        type="password"
                        placeholder="••••••••"
                        value={password}
                        required
                        disabled={isLoading}
                        onChange={(event) =>
                            setPassword(
                                event.target.value
                            )
                        }
                        className="w-full rounded-lg border border-gray-300 px-4 py-3 text-gray-900 outline-none transition focus:border-indigo-500 focus:ring-2 focus:ring-indigo-500/20 disabled:bg-gray-100"
                    />
                </div>

                {isRegistering && (
                    <div>
                        <label
                            htmlFor="confirm-password"
                            className="mb-1.5 block text-sm font-medium text-gray-700"
                        >
                            Confirm Password
                        </label>

                        <input
                            id="confirm-password"
                            type="password"
                            placeholder="••••••••"
                            value={confirmPassword}
                            required
                            disabled={isLoading}
                            onChange={(event) =>
                                setConfirmPassword(
                                    event.target.value
                                )
                            }
                            className="w-full rounded-lg border border-gray-300 px-4 py-3 text-gray-900 outline-none transition focus:border-indigo-500 focus:ring-2 focus:ring-indigo-500/20 disabled:bg-gray-100"
                        />
                    </div>
                )}

                <button
                    type="submit"
                    disabled={isLoading}
                    className="w-full rounded-lg bg-indigo-600 px-4 py-3 font-semibold text-white transition hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-50"
                >
                    {isLoading
                        ? "Please wait..."
                        : isRegistering
                            ? "Create Account"
                            : "Sign In"}
                </button>
            </form>

            <button
                type="button"
                onClick={toggleMode}
                disabled={isLoading}
                className="mt-4 w-full text-sm font-medium text-indigo-600 transition hover:text-indigo-700 disabled:opacity-50"
            >
                {isRegistering
                    ? "Already have an account? Sign In"
                    : "Don't have an account? Register"}
            </button>
        </div>
    );
}