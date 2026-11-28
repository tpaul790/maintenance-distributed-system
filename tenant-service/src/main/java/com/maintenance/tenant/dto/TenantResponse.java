package com.maintenance.tenant.dto;

import java.util.List;
import java.util.UUID;

public record TenantResponse(
        UUID id,
        String email,
        String role,
        List<ApartmentSummary> apartments
) {
}
