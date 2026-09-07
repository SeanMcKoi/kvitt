package com.backend.kvitt.auth;

public record LoginResponse(
        Long id,
        String email,
        String token
) {
}