package com.maintenance.utility.dto;

import com.maintenance.utility.entity.ApartmentRef;
import com.maintenance.utility.entity.Bill;
import com.maintenance.utility.entity.UserRef;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

public record BillResponse(
        UUID id,
        UUID apartmentId,
        UUID scaraId,
        String scaraDenumire,
        String numarApartament,
        UUID userId,
        String tenantEmail,
        Double valoareTotala,
        LocalDate lunaFacturare,
        String month,
        boolean statusTrimisa
) {
    public static BillResponse from(Bill bill) {
        ApartmentRef apt = bill.getApartment();
        UserRef tenant = apt.getUser();
        return new BillResponse(
                bill.getId(),
                apt.getId(),
                apt.getScara().getId(),
                apt.getScara().getDenumire(),
                apt.getNumarApartament(),
                tenant != null ? tenant.getId() : null,
                tenant != null ? tenant.getEmail() : null,
                bill.getValoareTotala(),
                bill.getLunaFacturare(),
                YearMonth.from(bill.getLunaFacturare()).toString(),
                Boolean.TRUE.equals(bill.getStatusTrimisa())
        );
    }
}
