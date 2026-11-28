package com.maintenance.tenant.dto;

import java.util.UUID;

public record ScaraResponse(UUID id, String denumire, long apartmentCount) {
}
