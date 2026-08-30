import { Outlet } from "react-router-dom";

import Navbar from "../components/layout/Navbar";

import type { User } from "../types/auth";

interface AppLayoutProps {
    user: User;
    onLogout: () => void;
}

export default function AppLayout({
    user,
    onLogout,
}: AppLayoutProps) {
    return (
        <div className="min-h-screen bg-gradient-to-br from-[#c4b5fd] via-[#a78bfa] to-[#8b5cf6] px-4 py-4 sm:px-6">
            <div className="mx-auto w-full max-w-6xl px-4 py-6 sm:px-6 lg:px-8">

                <Navbar
                    userEmail={user.email}
                    onLogout={onLogout}
                />

                <main className="mt-8">
                    <Outlet />
                </main>

            </div>
        </div>
    );
}
