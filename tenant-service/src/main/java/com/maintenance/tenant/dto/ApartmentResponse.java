package com.maintenance.tenant.dto;

import com.maintenance.tenant.entity.Apartment;

import java.util.UUID;

public record ApartmentResponse(
        UUID id,
        UUID entranceId,
        String number,
        Double usableArea,
        Integer occupants,
        TenantResponse tenant
) {

    public static ApartmentResponse from(Apartment apartment) {
        return new ApartmentResponse(
                apartment.getId(),
                apartment.getEntranceId(),
                apartment.getNumber(),
                apartment.getUsableArea(),
                apartment.getOccupants(),
                TenantResponse.from(apartment.getUser())
        );
    }
}
