package com.maintenance.utility.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.UUID;

public record IndexLogRequest(
        @NotNull UUID apartmentId,
        @NotNull @DecimalMin("0.0") Double indexApaRece,
        @NotNull @DecimalMin("0.0") Double indexApaCalda,
        LocalDate dataTransmisiei
) {
}
