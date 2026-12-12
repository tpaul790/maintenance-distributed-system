package com.maintenance.auth.dto;

import java.util.UUID;

public record TenantAccountResponse(UUID id, String email) {
}
