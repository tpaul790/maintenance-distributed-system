package com.maintenance.utility.domain;

import com.maintenance.utility.entity.ApartmentRef;
import org.springframework.stereotype.Component;

@Component
public class BillCalculator {

    public double compute(ApartmentRef apt, WaterUsage usage, Tariffs rates) {
        double raw = usage.cold() * rates.coldWater()
                + usage.hot() * rates.hotWater()
                + apt.getNumarPersoane() * rates.perPerson()
                + apt.getSuprafataUtila() * rates.perSqm();
        return Math.round(raw * 100.0) / 100.0;
    }
}
