package com.maintenance.tenant.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AssignTenantRequest(@NotBlank @Email @Size(max = 255) String email) {
}
