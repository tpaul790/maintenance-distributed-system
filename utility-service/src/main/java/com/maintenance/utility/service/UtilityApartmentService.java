package com.maintenance.utility.service;

import com.maintenance.utility.dto.UtilityApartmentResponse;
import com.maintenance.utility.entity.ApartmentRef;
import com.maintenance.utility.exception.BadRequestException;
import com.maintenance.utility.exception.ForbiddenException;
import com.maintenance.utility.exception.ResourceNotFoundException;
import com.maintenance.utility.repository.ApartmentRefRepository;
import com.maintenance.utility.security.AuthenticatedUser;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.UUID;

@Service
public class UtilityApartmentService {

    public static final Sort APARTMENT_SORT = Sort.by("scara.denumire", "numarApartament");

    private final ApartmentRefRepository apartmentRefRepository;

    public UtilityApartmentService(ApartmentRefRepository apartmentRefRepository) {
        this.apartmentRefRepository = apartmentRefRepository;
    }

    @Transactional(readOnly = true)
    public List<UtilityApartmentResponse> findVisibleApartments(AuthenticatedUser user) {
        List<ApartmentRef> apartments = user.isAdmin()
                ? apartmentRefRepository.findAll(APARTMENT_SORT)
                : apartmentRefRepository.findByUserId(user.userId(), APARTMENT_SORT);
        return apartments.stream().map(UtilityApartmentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ApartmentRef loadAccessibleApartment(AuthenticatedUser user, UUID apartmentId) {
        ApartmentRef apartment = apartmentRefRepository.findById(apartmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Apartment not found: " + apartmentId));
        assertApartmentAccess(user, apartment);
        return apartment;
    }

    public void assertApartmentAccess(AuthenticatedUser user, ApartmentRef apartment) {
        if (user.isAdmin()) {
            return;
        }
        if (apartment.getUser() == null || !user.userId().equals(apartment.getUser().getId())) {
            throw new ForbiddenException("You do not have access to this apartment");
        }
    }

    public static YearMonth parseYearMonth(String month) {
        try {
            return YearMonth.parse(month);
        } catch (DateTimeParseException e) {
            throw new BadRequestException("Invalid month format; expected YYYY-MM");
        }
    }
}
