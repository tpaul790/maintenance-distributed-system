package com.maintenance.utility.domain;

import com.maintenance.utility.dto.CalculateBillsRequest;

public record Tariffs(double coldWater, double hotWater, double perPerson, double perSqm) {

    public static final Tariffs DEFAULTS = new Tariffs(12.50, 28.00, 35.00, 2.50);

    public static Tariffs from(CalculateBillsRequest req) {
        return new Tariffs(
                req.pretApaRece() != null ? req.pretApaRece() : DEFAULTS.coldWater(),
                req.pretApaCalda() != null ? req.pretApaCalda() : DEFAULTS.hotWater(),
                req.taxaPersoana() != null ? req.taxaPersoana() : DEFAULTS.perPerson(),
                req.taxaSuprafata() != null ? req.taxaSuprafata() : DEFAULTS.perSqm()
        );
    }
}
