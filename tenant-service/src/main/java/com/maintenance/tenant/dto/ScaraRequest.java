package com.maintenance.tenant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ScaraRequest(@NotBlank @Size(max = 100) String denumire) {
}
