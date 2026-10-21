import type { LoginResponse, User } from "../types/auth";

const API_URL = "http://localhost:8080/api";

const TOKEN_KEY = "kvitt_token";
const USER_KEY = "kvitt_user";

export async function login(
  email: string,
  password: string,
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

    throw new Error(`Login failed: ${response.status} ${errorText}`);
  }

  const data: LoginResponse = await response.json();

  const user: User = {
    id: data.id,
    email: data.email,
  };

  localStorage.setItem(TOKEN_KEY, data.token);
  localStorage.setItem(USER_KEY, JSON.stringify(user));

  return data;
}

export async function register(email: string, password: string): Promise<void> {
  const response = await fetch(`${API_URL}/auth/register`, {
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
      throw new Error("An account with this email already exists.");
    }

    throw new Error(`Registration failed: ${response.status} ${errorText}`);
  }
}

export function getStoredToken(): string | null {
  const token = localStorage.getItem(TOKEN_KEY);

  // An expired token only gets 401s, so treat it as logged out
  if (token) {
    const expiry = getTokenExpiry(token);

    if (expiry === null || expiry <= Date.now()) {
      logout();
      return null;
    }
  }

  return token;
}

/**
 * When the token expires (its "exp" claim) in milliseconds since the epoch, or null if it
 * can't be read. The signature isn't checked here; the backend does that.
 */
export function getTokenExpiry(token: string): number | null {
  try {
    const payload = token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
    const { exp } = JSON.parse(atob(payload));

    return typeof exp === "number" ? exp * 1000 : null;
  } catch {
    return null;
  }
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
