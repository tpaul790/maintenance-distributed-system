package com.maintenance.tenant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateBuildingRequest(@NotBlank @Size(max = 255) String address) {
}
