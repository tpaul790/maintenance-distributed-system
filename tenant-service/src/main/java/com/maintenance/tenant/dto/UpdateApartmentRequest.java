package com.maintenance.tenant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record UpdateApartmentRequest(
        @NotBlank @Size(min = 0, max = 10) String number,
        @NotNull @Positive Double usableArea,
        @NotNull @PositiveOrZero Integer occupants
) {
}
