import type { LoginResponse } from "../types/auth";

const API_URL = "http://localhost:8080/api";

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

    return response.json();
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