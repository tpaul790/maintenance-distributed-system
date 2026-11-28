package com.maintenance.utility.security;

import com.maintenance.utility.entity.Role;

import java.util.UUID;

public record AuthenticatedUser(UUID userId, String email, Role role) {
    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
