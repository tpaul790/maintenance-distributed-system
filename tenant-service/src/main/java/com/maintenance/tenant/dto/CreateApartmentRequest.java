package com.maintenance.tenant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateApartmentRequest(
        @NotNull UUID entranceId,
        @NotBlank @Size(min = 3, max = 3) String number,
        @NotNull @Positive Double usableArea,
        @NotNull @PositiveOrZero Integer occupants
) {
}
