export interface User {
    id: number;
    email: string;
}

export interface LoginResponse {
    id: number;
    email: string;
    token: string;
}