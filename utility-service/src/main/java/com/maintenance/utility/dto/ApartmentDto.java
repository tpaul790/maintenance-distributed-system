package com.maintenance.utility.dto;

import com.maintenance.utility.entity.ApartmentRef;
import com.maintenance.utility.entity.UserRef;

import java.util.UUID;

public record ApartmentDto(
        UUID id,
        UUID scaraId,
        String scaraDenumire,
        String numarApartament,
        Double suprafataUtila,
        Integer numarPersoane,
        UUID userId,
        String tenantEmail
) {
    public static ApartmentDto from(ApartmentRef apt) {
        UserRef tenant = apt.getUser();
        return new ApartmentDto(
                apt.getId(),
                apt.getScara().getId(),
                apt.getScara().getDenumire(),
                apt.getNumarApartament(),
                apt.getSuprafataUtila(),
                apt.getNumarPersoane(),
                tenant != null ? tenant.getId() : null,
                tenant != null ? tenant.getEmail() : null
        );
    }
}
