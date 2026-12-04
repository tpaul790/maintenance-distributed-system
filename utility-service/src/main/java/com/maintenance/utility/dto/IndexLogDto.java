package com.maintenance.utility.dto;

import com.maintenance.utility.entity.ApartmentRef;
import com.maintenance.utility.entity.IndexLog;
import com.maintenance.utility.entity.UserRef;

import java.time.LocalDate;
import java.util.UUID;

public record IndexLogDto(
        UUID id,
        UUID apartmentId,
        UUID entranceId,
        String entranceName,
        String apartmentNumber,
        UUID userId,
        String tenantEmail,
        Double coldWaterIndex,
        Double hotWaterIndex,
        LocalDate submittedOn
) {
    public static IndexLogDto from(IndexLog log) {
        ApartmentRef apt = log.getApartment();
        UserRef tenant = apt.getUser();
        return new IndexLogDto(
                log.getId(),
                apt.getId(),
                apt.getEntrance().getId(),
                apt.getEntrance().getName(),
                apt.getApartmentNumber(),
                tenant != null ? tenant.getId() : null,
                tenant != null ? tenant.getEmail() : null,
                log.getColdWaterIndex(),
                log.getHotWaterIndex(),
                log.getSubmittedOn()
        );
    }
}
