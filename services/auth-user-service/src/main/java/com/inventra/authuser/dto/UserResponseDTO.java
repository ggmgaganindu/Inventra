package com.inventra.authuser.dto;

import com.inventra.authuser.entity.User;

import java.time.Instant;

public record UserResponseDTO(
        Long id,
        String email,
        String fullName,
        boolean active,
        String role,
        Instant createdAt,
        Instant updatedAt
) {
    public static UserResponseDTO from(User user) {
        return new UserResponseDTO(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.isActive(),
                user.getRole().getName().name(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
