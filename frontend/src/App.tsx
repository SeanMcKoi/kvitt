import { useState } from "react";

import {
    BrowserRouter,
    Navigate,
    Route,
    Routes,
} from "react-router-dom";

import type { User } from "./types/auth";

import {
    getStoredToken,
    getStoredUser,
    logout,
} from "./services/authService";

import LoginPage from "./pages/LoginPage";
import DashboardPage from "./pages/DashboardPage";
import ReceiptsPage from "./pages/ReceiptsPage";
import AnalyticsPage from "./pages/AnalyticsPage";
import BudgetPage from "./pages/BudgetPage";

import ProtectedRoute from "./components/auth/ProtectedRoute";
import AppLayout from "./layouts/AppLayout";

export default function App() {
    const [user, setUser] = useState<User | null>(
        getStoredUser()
    );

    const [token, setToken] = useState<string | null>(
        getStoredToken()
    );

    const isAuthenticated =
        user !== null && token !== null;

    const handleLogin = (
        loggedInUser: User,
        authToken: string
    ) => {
        setUser(loggedInUser);
        setToken(authToken);
    };

    const handleLogout = () => {
        setUser(null);
        setToken(null);
        logout();
    };

    return (
        <BrowserRouter>
            <Routes>

                {/* Public route */}

                <Route
                    path="/login"
                    element={
                        isAuthenticated ? (
                            <Navigate
                                to="/dashboard"
                                replace
                            />
                        ) : (
                            <LoginPage
                                onLogin={handleLogin}
                            />
                        )
                    }
                />

                {/* Protected routes */}

                <Route element={<ProtectedRoute />}>
                    <Route
                        element={
                            user && token ? (
                                <AppLayout
                                    user={user}
                                    token={token}
                                    onLogout={
                                        handleLogout
                                    }
                                />
                            ) : null
                        }
                    >
                        <Route
                            path="/dashboard"
                            element={
                                user && token ? (
                                    <DashboardPage
                                        user={user}
                                        token={token}
                                        onLogout={
                                            handleLogout
                                        }
                                    />
                                ) : null
                            }
                        />

                        <Route
                            path="/receipts"
                            element={
                                user && token ? (
                                    <ReceiptsPage
                                        user={user}
                                        token={token}
                                    />
                                ) : null
                            }
                        />

                        <Route
                            path="/analytics"
                            element={
                                user && token ? (
                                    <AnalyticsPage
                                        user={user}
                                        token={token}
                                    />
                                ) : null
                            }
                        />

                        <Route
                            path="/budget"
                            element={
                                user && token ? (
                                    <BudgetPage
                                        user={user}
                                        token={token}
                                    />
                                ) : null
                            }
                        />
                    </Route>
                </Route>

                {/* Root */}

                <Route
                    path="/"
                    element={
                        <Navigate
                            to={
                                isAuthenticated
                                    ? "/dashboard"
                                    : "/login"
                            }
                            replace
                        />
                    }
                />

                {/* Unknown routes */}

                <Route
                    path="*"
                    element={
                        <Navigate
                            to={
                                isAuthenticated
                                    ? "/dashboard"
                                    : "/login"
                            }
                            replace
                        />
                    }
                />

            </Routes>
        </BrowserRouter>
    );
}