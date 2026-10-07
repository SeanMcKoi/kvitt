package com.backend.authservice.user;

public record CreateUserRequest(
        String email,
        String password
) {
}