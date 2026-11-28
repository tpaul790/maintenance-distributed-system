package com.maintenance.utility.dto;

import java.util.List;

public record CalculateBillsResponse(
        String month,
        int created,
        int updated,
        int skipped,
        int missingReadings,
        List<BillDto> bills
) {
}
