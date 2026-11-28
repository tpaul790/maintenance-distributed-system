package com.maintenance.tenant.service;

import com.maintenance.tenant.dto.ApartmentSummary;
import com.maintenance.tenant.dto.CreateTenantRequest;
import com.maintenance.tenant.dto.TenantResponse;
import com.maintenance.tenant.dto.UpdateTenantRequest;
import com.maintenance.tenant.entity.Role;
import com.maintenance.tenant.entity.TenantUser;
import com.maintenance.tenant.exception.BadRequestException;
import com.maintenance.tenant.exception.ConflictException;
import com.maintenance.tenant.exception.ResourceNotFoundException;
import com.maintenance.tenant.repository.ApartmentRepository;
import com.maintenance.tenant.repository.TenantUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class TenantUserService {

    private final TenantUserRepository tenantUserRepository;
    private final ApartmentRepository apartmentRepository;
    private final PasswordEncoder passwordEncoder;

    public TenantUserService(
            TenantUserRepository tenantUserRepository,
            ApartmentRepository apartmentRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.tenantUserRepository = tenantUserRepository;
        this.apartmentRepository = apartmentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<TenantResponse> findAll() {
        List<TenantUser> tenants = tenantUserRepository.findByRoleOrderByEmailAsc(Role.TENANT);
        if (tenants.isEmpty()) {
            return List.of();
        }
        List<UUID> ids = tenants.stream().map(TenantUser::getId).toList();
        Map<UUID, List<ApartmentSummary>> apartmentsByUser = apartmentRepository
                .findByUserIdIn(ids, ApartmentService.DEFAULT_SORT)
                .stream()
                .collect(Collectors.groupingBy(
                        a -> a.getUser().getId(),
                        Collectors.mapping(ApartmentSummary::from, Collectors.toList())
                ));
        return tenants.stream()
                .map(u -> toResponse(u, apartmentsByUser.getOrDefault(u.getId(), List.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    public TenantResponse findById(UUID id) {
        TenantUser user = loadTenant(id);
        return toResponse(user, loadApartments(id));
    }

    @Transactional
    public TenantResponse create(CreateTenantRequest request) {
        String email = normalizeEmail(request.email());
        if (tenantUserRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email already in use: " + email);
        }
        TenantUser saved = tenantUserRepository.save(
                new TenantUser(email, passwordEncoder.encode(request.password()), Role.TENANT)
        );
        return toResponse(saved, List.of());
    }

    @Transactional
    public TenantResponse update(UUID id, UpdateTenantRequest request) {
        TenantUser user = loadTenant(id);
        String email = normalizeEmail(request.email());
        if (tenantUserRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ConflictException("Email already in use: " + email);
        }
        user.setEmail(email);
        if (request.password() != null) {
            if (request.password().isBlank()) {
                throw new BadRequestException("Password must not be blank");
            }
            user.setPasswordHash(passwordEncoder.encode(request.password()));
        }
        TenantUser saved = tenantUserRepository.save(user);
        return toResponse(saved, loadApartments(id));
    }

    @Transactional
    public void delete(UUID id) {
        TenantUser user = loadTenant(id);
        if (apartmentRepository.existsByUserId(id)) {
            throw new ConflictException("Cannot delete tenant while assigned to an apartment");
        }
        tenantUserRepository.delete(user);
        tenantUserRepository.flush();
    }

    private TenantUser loadTenant(UUID id) {
        return tenantUserRepository.findByIdAndRole(id, Role.TENANT)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant not found: " + id));
    }

    private List<ApartmentSummary> loadApartments(UUID userId) {
        return apartmentRepository.findByUserId(userId, ApartmentService.DEFAULT_SORT).stream()
                .map(ApartmentSummary::from)
                .toList();
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }

    private static TenantResponse toResponse(TenantUser user, List<ApartmentSummary> apartments) {
        return new TenantResponse(user.getId(), user.getEmail(), user.getRole().name(), apartments);
    }
}
