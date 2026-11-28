package com.maintenance.utility.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CalculateBillsRequest(
        @NotBlank @Pattern(regexp = "^\\d{4}-(0[1-9]|1[0-2])$", message = "must be formatted as YYYY-MM")
        String month,
        @DecimalMin("0.0") Double pretApaRece,
        @DecimalMin("0.0") Double pretApaCalda,
        @DecimalMin("0.0") Double taxaPersoana,
        @DecimalMin("0.0") Double taxaSuprafata,
        Boolean recalculateDrafts
) {
}
