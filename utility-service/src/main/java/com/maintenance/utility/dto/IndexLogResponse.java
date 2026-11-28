package com.maintenance.utility.dto;

import com.maintenance.utility.entity.ApartmentRef;
import com.maintenance.utility.entity.IndexLog;
import com.maintenance.utility.entity.UserRef;

import java.time.LocalDate;
import java.util.UUID;

public record IndexLogResponse(
        UUID id,
        UUID apartmentId,
        UUID scaraId,
        String scaraDenumire,
        String numarApartament,
        UUID userId,
        String tenantEmail,
        Double indexApaRece,
        Double indexApaCalda,
        LocalDate dataTransmisiei
) {
    public static IndexLogResponse from(IndexLog log) {
        ApartmentRef apt = log.getApartment();
        UserRef tenant = apt.getUser();
        return new IndexLogResponse(
                log.getId(),
                apt.getId(),
                apt.getScara().getId(),
                apt.getScara().getDenumire(),
                apt.getNumarApartament(),
                tenant != null ? tenant.getId() : null,
                tenant != null ? tenant.getEmail() : null,
                log.getIndexApaRece(),
                log.getIndexApaCalda(),
                log.getDataTransmisiei()
        );
    }
}
