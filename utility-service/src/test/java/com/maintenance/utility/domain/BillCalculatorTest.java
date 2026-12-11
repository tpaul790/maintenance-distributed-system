package com.maintenance.utility.domain;

import com.maintenance.utility.entity.ApartmentRef;
import com.maintenance.utility.entity.BuildingRef;
import com.maintenance.utility.entity.EntranceRef;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class BillCalculatorTest {

    private final BillCalculator calculator = new BillCalculator();

    @Test
    void computesWithDefaultTariffsAndRoundsToTwoDecimals() {
        ApartmentRef apt = new ApartmentRef(
                UUID.randomUUID(), new EntranceRef(UUID.randomUUID(), "Entrance A", new BuildingRef(UUID.randomUUID(), UUID.randomUUID())), "1", 52.5, 2, null);

        // 4*12.50 + 2*28.00 + 2*35.00 + 52.5*2.50 = 50 + 56 + 70 + 131.25 = 307.25
        double total = calculator.compute(apt, new WaterUsage(4.0, 2.0), Tariffs.DEFAULTS);

        assertThat(total).isEqualTo(307.25);
    }

    @Test
    void computesWithCustomTariffs() {
        ApartmentRef apt = new ApartmentRef(
                UUID.randomUUID(), new EntranceRef(UUID.randomUUID(), "Entrance B", new BuildingRef(UUID.randomUUID(), UUID.randomUUID())), "2", 33.33, 1, null);
        Tariffs custom = new Tariffs(10.0, 20.0, 15.0, 1.0);

        // 1.111*10 + 0.5*20 + 1*15 + 33.33*1 = 11.11 + 10 + 15 + 33.33 = 69.44
        double total = calculator.compute(apt, new WaterUsage(1.111, 0.5), custom);

        assertThat(total).isEqualTo(69.44);
    }
}
