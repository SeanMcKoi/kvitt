package com.backend.kvitt.auth;

public record LoginRequest(
        String email,
        String password
) {
}