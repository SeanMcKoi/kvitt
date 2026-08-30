import type { LoginResponse, User } from "../types/auth";

const API_URL = "http://localhost:8080/api";

const TOKEN_KEY = "kvitt_token";
const USER_KEY = "kvitt_user";

export async function login(
    email: string,
    password: string
): Promise<LoginResponse> {
    const response = await fetch(`${API_URL}/auth/login`, {
        method: "POST",
        headers: {
            "Content-Type": "application/json",
        },
        body: JSON.stringify({
            email,
            password,
        }),
    });

    if (!response.ok) {
        const errorText = await response.text();

        if (response.status === 401) {
            throw new Error("Invalid email or password.");
        }

        throw new Error(
            `Login failed: ${response.status} ${errorText}`
        );
    }

    const data: LoginResponse = await response.json();

    // Create User object from backend response
    const user: User = {
        id: data.id,
        email: data.email,
    };

    // Persist authentication
    localStorage.setItem(TOKEN_KEY, data.token);
    localStorage.setItem(USER_KEY, JSON.stringify(user));

    return data;
}

export async function register(
    email: string,
    password: string
): Promise<void> {
    const response = await fetch(`${API_URL}/users`, {
        method: "POST",
        headers: {
            "Content-Type": "application/json",
        },
        body: JSON.stringify({
            email,
            password,
        }),
    });

    if (!response.ok) {
        const errorText = await response.text();

        if (response.status === 409) {
            throw new Error(
                "An account with this email already exists."
            );
        }

        throw new Error(
            `Registration failed: ${response.status} ${errorText}`
        );
    }
}

export function getStoredToken(): string | null {
    return localStorage.getItem(TOKEN_KEY);
}

export function getStoredUser(): User | null {
    const storedUser = localStorage.getItem(USER_KEY);

    if (!storedUser) {
        return null;
    }

    try {
        return JSON.parse(storedUser) as User;
    } catch {
        return null;
    }
}

export function logout() {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
}