package com.maintenance.tenant.dto;

import com.maintenance.tenant.entity.Apartment;
import com.maintenance.tenant.entity.TenantUser;

import java.util.UUID;

public record ApartmentResponse(
        UUID id,
        UUID scaraId,
        String scaraDenumire,
        String numarApartament,
        Double suprafataUtila,
        Integer numarPersoane,
        UUID userId,
        String tenantEmail
) {
    public static ApartmentResponse from(Apartment apartment) {
        TenantUser tenant = apartment.getUser();
        return new ApartmentResponse(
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
