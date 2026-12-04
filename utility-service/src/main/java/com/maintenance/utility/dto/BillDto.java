package com.maintenance.utility.dto;

import com.maintenance.utility.entity.ApartmentRef;
import com.maintenance.utility.entity.Bill;
import com.maintenance.utility.entity.UserRef;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

public record BillDto(
        UUID id,
        UUID apartmentId,
        UUID entranceId,
        String entranceName,
        String apartmentNumber,
        UUID userId,
        String tenantEmail,
        Double totalAmount,
        LocalDate billingMonth,
        String month,
        boolean published
) {
    public static BillDto from(Bill bill) {
        ApartmentRef apt = bill.getApartment();
        UserRef tenant = apt.getUser();
        return new BillDto(
                bill.getId(),
                apt.getId(),
                apt.getEntrance().getId(),
                apt.getEntrance().getName(),
                apt.getApartmentNumber(),
                tenant != null ? tenant.getId() : null,
                tenant != null ? tenant.getEmail() : null,
                bill.getTotalAmount(),
                bill.getBillingMonth(),
                YearMonth.from(bill.getBillingMonth()).toString(),
                bill.isPublished()
        );
    }
}
