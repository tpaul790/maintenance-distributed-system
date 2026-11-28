package com.maintenance.utility.dto;

import java.util.List;

public record CalculateBillsResponse(
        String month,
        int createdCount,
        int updatedCount,
        int skippedPublishedCount,
        int missingIndexApartmentCount,
        List<BillResponse> bills
) {
}
