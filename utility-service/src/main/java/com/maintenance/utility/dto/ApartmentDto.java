package com.maintenance.utility.dto;

import com.maintenance.utility.entity.ApartmentRef;
import com.maintenance.utility.entity.UserRef;

import java.util.UUID;

public record ApartmentDto(
        UUID id,
        UUID entranceId,
        String entranceName,
        String apartmentNumber,
        Double usableArea,
        Integer personsCount,
        UUID userId,
        String tenantEmail
) {
    public static ApartmentDto from(ApartmentRef apt) {
        UserRef tenant = apt.getUser();
        return new ApartmentDto(
                apt.getId(),
                apt.getEntrance().getId(),
                apt.getEntrance().getName(),
                apt.getApartmentNumber(),
                apt.getUsableArea(),
                apt.getPersonsCount(),
                tenant != null ? tenant.getId() : null,
                tenant != null ? tenant.getEmail() : null
        );
    }
}
