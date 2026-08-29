import { useNavigate } from "react-router-dom";

import LoginForm from "../components/auth/LoginForm";
import type { User } from "../types/auth";

interface LoginPageProps {
    onLogin: (
        user: User,
        token: string
    ) => void;
}

export default function LoginPage({
                                      onLogin,
                                  }: LoginPageProps) {
    const navigate = useNavigate();

    const handleLogin = (
        user: User,
        token: string
    ) => {
        onLogin(user, token);
        navigate("/dashboard");
    };

    return (
        <main className="flex min-h-screen items-center justify-center bg-linear-to-br from-indigo-500 to-purple-600 p-6">
            <div className="w-full max-w-md rounded-2xl bg-white p-8 shadow-2xl">
                <LoginForm
                    onLogin={handleLogin}
                />
            </div>
        </main>
    );
}