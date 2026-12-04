package com.maintenance.utility.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CalculateBillsRequest(
        @NotBlank @Pattern(regexp = "^\\d{4}-(0[1-9]|1[0-2])$", message = "must be formatted as YYYY-MM")
        String month,
        @DecimalMin("0.0") Double coldWaterPrice,
        @DecimalMin("0.0") Double hotWaterPrice,
        @DecimalMin("0.0") Double personFee,
        @DecimalMin("0.0") Double areaFee,
        Boolean recalculateDrafts
) {
}
