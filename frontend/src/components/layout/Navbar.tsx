import { useState, type ReactNode } from "react";
import {
    NavLink,
    useNavigate,
} from "react-router-dom";

interface NavbarProps {
    userEmail: string;
    onLogout: () => void;
    actions?: ReactNode;
}

export default function Navbar({
    userEmail,
    onLogout,
    actions,
}: NavbarProps) {
    const [isOpen, setIsOpen] = useState(false);

    const navigate = useNavigate();

    const handleLogout = () => {
        setIsOpen(false);
        onLogout();
        navigate("/login");
    };

    const linkClass = ({
        isActive,
    }: {
        isActive: boolean;
    }) =>
        `flex w-full items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition ${
    isActive
        ? "bg-indigo-50 text-indigo-700"
        : "text-slate-600 hover:bg-slate-50 hover:text-slate-900"
}`;

    return (
        <nav className="flex items-center justify-between">

            {/* Logo */}

            <button
                type="button"
                onClick={() => navigate("/dashboard")}
                className="flex items-center w-auto bg-transparent p-0 text-left hover:bg-transparent"
            >
                {/* Visual Anchor for Logo */}
                <img
                    src="/logo.png"
                    alt="Kvitt Logo"
                    className="h-8 w-8 object-contain"
                />
                <span className="text-2xl font-bold tracking-tight text-slate-900">
                    Kvitt
                </span>
            </button>

            <div className="flex items-center gap-2">

                {actions}

                {/* Menu */}

                <div className="relative">

                    <button
                        type="button"
                        onClick={() =>
                            setIsOpen((open) => !open)
                        }
                        aria-label="Open navigation menu"
                        aria-expanded={isOpen}
                        className="flex w-auto items-center gap-2 rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm font-medium text-slate-700 shadow-sm transition hover:border-slate-300 hover:bg-slate-50"
                    >
                        <span className="text-lg leading-none">
                            ☰
                        </span>

                        <span className="hidden sm:inline">
                            Menu
                        </span>
                    </button>

                    {isOpen && (
                        <>
                            {/* Backdrop */}

                            <button
                                type="button"
                                aria-label="Close menu"
                                onClick={() =>
                                    setIsOpen(false)
                                }
                                className="fixed inset-0 z-10 h-full w-full cursor-default bg-transparent"
                            />

                            {/* Dropdown */}

                            <div className="absolute right-0 z-20 mt-2 w-64 overflow-hidden rounded-xl border border-slate-200 bg-white shadow-lg">

                                {/* User */}

                                <div className="border-b border-slate-100 px-4 py-3">
                                    <p className="text-xs font-medium uppercase tracking-wide text-slate-400">
                                        Signed in as
                                    </p>

                                    <p className="mt-1 truncate text-sm font-medium text-slate-800">
                                        {userEmail}
                                    </p>
                                </div>

                                {/* Navigation */}

                                <div className="space-y-1 p-2">

                                    <NavLink
                                        to="/dashboard"
                                        className={linkClass}
                                        onClick={() =>
                                            setIsOpen(false)
                                        }
                                    >
                                        <span>
                                            🏠
                                        </span>

                                        Dashboard
                                    </NavLink>

                                    <NavLink
                                        to="/receipts"
                                        className={linkClass}
                                        onClick={() =>
                                            setIsOpen(false)
                                        }
                                    >
                                        <span>
                                            🧾
                                        </span>

                                        Receipts
                                    </NavLink>

                                    <NavLink
                                        to="/budget"
                                        className={linkClass}
                                        onClick={() =>
                                            setIsOpen(false)
                                        }
                                    >
                                        <span>
                                            💰
                                        </span>

                                        Budget
                                    </NavLink>

                                    <NavLink
                                        to="/analytics"
                                        className={linkClass}
                                        onClick={() =>
                                            setIsOpen(false)
                                        }
                                    >
                                        <span>
                                            📊
                                        </span>

                                        Analytics
                                    </NavLink>

                                </div>

                                {/* Logout */}

                                <div className="border-t border-slate-100 p-2">
                                    <button
                                        type="button"
                                        onClick={handleLogout}
                                        className="w-full rounded-lg px-3 py-2.5 text-left text-sm font-medium text-red-600 transition hover:bg-red-50"
                                    >
                                        <span className="mr-3">
                                            ↪
                                        </span>

                                        Logout
                                    </button>
                                </div>

                            </div>
                        </>
                    )}

                </div>

            </div>

        </nav>
    );
}