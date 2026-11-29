package com.maintenance.tenant.dto;

import com.maintenance.tenant.entity.Apartment;
import com.maintenance.tenant.entity.Entrance;

import java.util.UUID;

public record ApartmentOverviewResponse(
        UUID id,
        String number,
        Double usableArea,
        Integer occupants,
        EntranceResponse entrance,
        UUID userId
) {

    public static ApartmentOverviewResponse from(Apartment apartment, Entrance entrance) {
        return new ApartmentOverviewResponse(
                apartment.getId(),
                apartment.getNumber(),
                apartment.getUsableArea(),
                apartment.getOccupants(),
                EntranceResponse.from(entrance),
                apartment.getUserId()
        );
    }
}
