package com.maintenance.tenant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EntranceRequest(@NotBlank @Size(max = 100) String name) {
}
