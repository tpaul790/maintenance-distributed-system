package com.maintenance.utility.dto;

import java.util.List;

public record PublishBillsResponse(
        String month,
        int published,
        List<BillDto> bills
) {
}
