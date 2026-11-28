package com.maintenance.utility.service;

import com.maintenance.utility.dto.ApartmentDto;
import com.maintenance.utility.entity.ApartmentRef;
import com.maintenance.utility.exception.BadRequestException;
import com.maintenance.utility.exception.ForbiddenException;
import com.maintenance.utility.exception.ResourceNotFoundException;
import com.maintenance.utility.repository.ApartmentRepository;
import com.maintenance.utility.security.AuthenticatedUser;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.UUID;

@Service
public class AccessGuard {

    public static final Sort APT_SORT = Sort.by("scara.denumire", "numarApartament");

    private final ApartmentRepository apartments;

    public AccessGuard(ApartmentRepository apartments) {
        this.apartments = apartments;
    }

    @Transactional(readOnly = true)
    public List<ApartmentDto> listApartments(AuthenticatedUser user) {
        List<ApartmentRef> visible = user.isAdmin()
                ? apartments.findAll(APT_SORT)
                : apartments.findByUserId(user.id(), APT_SORT);
        return visible.stream().map(ApartmentDto::from).toList();
    }

    @Transactional(readOnly = true)
    public ApartmentRef loadApartment(AuthenticatedUser user, UUID apartmentId) {
        ApartmentRef apt = apartments.findById(apartmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Apartment not found: " + apartmentId));
        assertOwns(user, apt);
        return apt;
    }

    public void assertOwns(AuthenticatedUser user, ApartmentRef apt) {
        if (user.isAdmin()) {
            return;
        }
        if (apt.getUser() == null || !user.id().equals(apt.getUser().getId())) {
            throw new ForbiddenException("You do not have access to this apartment");
        }
    }

    public void requireAdmin(AuthenticatedUser user) {
        if (!user.isAdmin()) {
            throw new ForbiddenException("Only administrators can perform this action");
        }
    }

    public YearMonth parseMonth(String raw) {
        try {
            return YearMonth.parse(raw.trim());
        } catch (DateTimeParseException e) {
            throw new BadRequestException("Invalid month format; expected YYYY-MM");
        }
    }

    public YearMonth parseOptionalMonth(String raw) {
        return (raw == null || raw.isBlank()) ? null : parseMonth(raw);
    }
}
