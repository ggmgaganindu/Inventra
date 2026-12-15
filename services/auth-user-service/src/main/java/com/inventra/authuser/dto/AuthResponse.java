package com.inventra.authuser.dto;

public record AuthResponse(String token, String tokenType, UserResponseDTO user) {
    public AuthResponse(String token, UserResponseDTO user) {
        this(token, "Bearer", user);
    }
}
