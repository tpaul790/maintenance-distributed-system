package com.maintenance.utility.dto;

import com.maintenance.utility.entity.ApartmentRef;
import com.maintenance.utility.entity.UserRef;

import java.util.UUID;

public record UtilityApartmentResponse(
        UUID id,
        UUID scaraId,
        String scaraDenumire,
        String numarApartament,
        Double suprafataUtila,
        Integer numarPersoane,
        UUID userId,
        String tenantEmail
) {
    public static UtilityApartmentResponse from(ApartmentRef apartment) {
        UserRef tenant = apartment.getUser();
        return new UtilityApartmentResponse(
                apartment.getId(),
                apartment.getScara().getId(),
                apartment.getScara().getDenumire(),
                apartment.getNumarApartament(),
                apartment.getSuprafataUtila(),
                apartment.getNumarPersoane(),
                tenant != null ? tenant.getId() : null,
                tenant != null ? tenant.getEmail() : null
        );
    }
}
