package com.maintenance.tenant.dto;

import com.maintenance.tenant.entity.UserRef;

import java.util.UUID;

public record TenantResponse(UUID id, String firstName, String lastName) {

    public static TenantResponse from(UserRef user) {
        return user == null ? null : new TenantResponse(user.getId(), user.getFirstName(), user.getLastName());
    }
}
