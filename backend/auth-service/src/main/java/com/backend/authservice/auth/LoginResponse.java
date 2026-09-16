package com.backend.authservice.auth;

public record LoginResponse(
        Long id,
        String email,
        String token
) {
}