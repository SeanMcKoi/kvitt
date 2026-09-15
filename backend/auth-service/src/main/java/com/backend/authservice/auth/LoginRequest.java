package com.backend.authservice.auth;

public record LoginRequest(
        String email,
        String password
) {
}