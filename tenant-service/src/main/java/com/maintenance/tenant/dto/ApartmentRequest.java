package com.maintenance.tenant.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record ApartmentRequest(
        @NotNull UUID scaraId,
        @NotBlank @Size(max = 20) String numarApartament,
        @NotNull @DecimalMin(value = "0.0", inclusive = false) Double suprafataUtila,
        @NotNull @Min(0) Integer numarPersoane,
        UUID userId
) {
}
