package com.maintenance.tenant.dto;

import com.maintenance.tenant.entity.Apartment;

import java.util.UUID;

public record ApartmentSummary(
        UUID id,
        UUID scaraId,
        String scaraDenumire,
        String numarApartament,
        Double suprafataUtila,
        Integer numarPersoane
) {
    public static ApartmentSummary from(Apartment apartment) {
        return new ApartmentSummary(
                apartment.getId(),
                apartment.getScara().getId(),
                apartment.getScara().getDenumire(),
                apartment.getNumarApartament(),
                apartment.getSuprafataUtila(),
                apartment.getNumarPersoane()
        );
    }
}
