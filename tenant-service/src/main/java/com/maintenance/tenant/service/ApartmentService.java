package com.maintenance.tenant.service;

import com.maintenance.tenant.dto.ApartmentRequest;
import com.maintenance.tenant.dto.ApartmentResponse;
import com.maintenance.tenant.dto.AssignTenantRequest;
import com.maintenance.tenant.entity.Apartment;
import com.maintenance.tenant.entity.Role;
import com.maintenance.tenant.entity.Scara;
import com.maintenance.tenant.entity.TenantUser;
import com.maintenance.tenant.exception.BadRequestException;
import com.maintenance.tenant.exception.ConflictException;
import com.maintenance.tenant.exception.ResourceNotFoundException;
import com.maintenance.tenant.repository.ApartmentRepository;
import com.maintenance.tenant.repository.ScaraRepository;
import com.maintenance.tenant.repository.TenantUserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ApartmentService {

    public static final Sort DEFAULT_SORT = Sort.by("scara.denumire", "numarApartament");

    private final ApartmentRepository apartmentRepository;
    private final ScaraRepository scaraRepository;
    private final TenantUserRepository tenantUserRepository;

    public ApartmentService(
            ApartmentRepository apartmentRepository,
            ScaraRepository scaraRepository,
            TenantUserRepository tenantUserRepository
    ) {
        this.apartmentRepository = apartmentRepository;
        this.scaraRepository = scaraRepository;
        this.tenantUserRepository = tenantUserRepository;
    }

    @Transactional(readOnly = true)
    public List<ApartmentResponse> findAll(UUID scaraId, UUID userId) {
        List<Apartment> apartments;
        if (scaraId != null && userId != null) {
            apartments = apartmentRepository.findByScaraIdAndUserId(scaraId, userId, DEFAULT_SORT);
        } else if (scaraId != null) {
            apartments = apartmentRepository.findByScaraId(scaraId, DEFAULT_SORT);
        } else if (userId != null) {
            apartments = apartmentRepository.findByUserId(userId, DEFAULT_SORT);
        } else {
            apartments = apartmentRepository.findAll(DEFAULT_SORT);
        }
        return apartments.stream().map(ApartmentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ApartmentResponse> findByScaraId(UUID scaraId) {
        if (!scaraRepository.existsById(scaraId)) {
            throw new ResourceNotFoundException("Scara not found: " + scaraId);
        }
        return apartmentRepository.findByScaraId(scaraId, DEFAULT_SORT).stream()
                .map(ApartmentResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ApartmentResponse findById(UUID id) {
        return ApartmentResponse.from(loadApartment(id));
    }

    @Transactional
    public ApartmentResponse create(ApartmentRequest request) {
        Scara scara = loadScara(request.scaraId());
        String numar = request.numarApartament().trim();
        if (apartmentRepository.existsByScaraIdAndNumarApartamentIgnoreCase(scara.getId(), numar)) {
            throw new ConflictException("Apartment already exists in this staircase: " + numar);
        }
        TenantUser tenant = resolveTenant(request.userId());
        Apartment saved = apartmentRepository.save(
                new Apartment(scara, numar, request.suprafataUtila(), request.numarPersoane(), tenant)
        );
        return ApartmentResponse.from(saved);
    }

    @Transactional
    public ApartmentResponse update(UUID id, ApartmentRequest request) {
        Apartment apartment = loadApartment(id);
        Scara scara = loadScara(request.scaraId());
        String numar = request.numarApartament().trim();
        if (apartmentRepository.existsByScaraIdAndNumarApartamentIgnoreCaseAndIdNot(scara.getId(), numar, id)) {
            throw new ConflictException("Apartment already exists in this staircase: " + numar);
        }
        TenantUser tenant = resolveTenant(request.userId());
        apartment.setScara(scara);
        apartment.setNumarApartament(numar);
        apartment.setSuprafataUtila(request.suprafataUtila());
        apartment.setNumarPersoane(request.numarPersoane());
        apartment.setUser(tenant);
        return ApartmentResponse.from(apartmentRepository.save(apartment));
    }

    @Transactional
    public ApartmentResponse assignTenant(UUID id, AssignTenantRequest request) {
        Apartment apartment = loadApartment(id);
        TenantUser tenant = resolveTenant(request != null ? request.userId() : null);
        apartment.setUser(tenant);
        return ApartmentResponse.from(apartmentRepository.save(apartment));
    }

    @Transactional
    public void delete(UUID id) {
        Apartment apartment = loadApartment(id);
        apartmentRepository.delete(apartment);
        apartmentRepository.flush();
    }

    private Apartment loadApartment(UUID id) {
        return apartmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Apartment not found: " + id));
    }

    private Scara loadScara(UUID scaraId) {
        return scaraRepository.findById(scaraId)
                .orElseThrow(() -> new ResourceNotFoundException("Scara not found: " + scaraId));
    }

    private TenantUser resolveTenant(UUID userId) {
        if (userId == null) {
            return null;
        }
        TenantUser user = tenantUserRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        if (user.getRole() != Role.TENANT) {
            throw new BadRequestException("Only users with TENANT role can be assigned to an apartment");
        }
        return user;
    }
}
