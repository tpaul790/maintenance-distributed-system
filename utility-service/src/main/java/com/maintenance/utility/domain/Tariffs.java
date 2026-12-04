package com.maintenance.utility.domain;

import com.maintenance.utility.dto.CalculateBillsRequest;

public record Tariffs(double coldWater, double hotWater, double perPerson, double perSqm) {

    public static final Tariffs DEFAULTS = new Tariffs(12.50, 28.00, 35.00, 2.50);

    public static Tariffs from(CalculateBillsRequest req) {
        return new Tariffs(
                req.coldWaterPrice() != null ? req.coldWaterPrice() : DEFAULTS.coldWater(),
                req.hotWaterPrice() != null ? req.hotWaterPrice() : DEFAULTS.hotWater(),
                req.personFee() != null ? req.personFee() : DEFAULTS.perPerson(),
                req.areaFee() != null ? req.areaFee() : DEFAULTS.perSqm()
        );
    }
}
