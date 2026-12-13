package com.inventra.authuser.dto;

import com.inventra.authuser.entity.RoleName;
import jakarta.validation.constraints.NotNull;

public record RoleUpdateRequest(@NotNull RoleName role) {
}
