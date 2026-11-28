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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApartmentServiceTest {

    @Mock
    private ApartmentRepository apartmentRepository;

    @Mock
    private ScaraRepository scaraRepository;

    @Mock
    private TenantUserRepository tenantUserRepository;

    @InjectMocks
    private ApartmentService apartmentService;

    @Test
    void createWithoutTenantSucceeds() {
        UUID scaraId = UUID.randomUUID();
        UUID aptId = UUID.randomUUID();
        Scara scara = scara(scaraId, "Scara A");

        when(scaraRepository.findById(scaraId)).thenReturn(Optional.of(scara));
        when(apartmentRepository.existsByScaraIdAndNumarApartamentIgnoreCase(scaraId, "10")).thenReturn(false);
        when(apartmentRepository.save(any(Apartment.class))).thenAnswer(inv -> {
            Apartment a = inv.getArgument(0);
            org.springframework.test.util.ReflectionTestUtils.setField(a, "id", aptId);
            return a;
        });

        ApartmentResponse response = apartmentService.create(new ApartmentRequest(scaraId, " 10 ", 54.5, 2, null));

        assertThat(response.id()).isEqualTo(aptId);
        assertThat(response.scaraId()).isEqualTo(scaraId);
        assertThat(response.scaraDenumire()).isEqualTo("Scara A");
        assertThat(response.numarApartament()).isEqualTo("10");
        assertThat(response.userId()).isNull();
        assertThat(response.tenantEmail()).isNull();
    }

    @Test
    void createWithTenantSucceeds() {
        UUID scaraId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID aptId = UUID.randomUUID();
        Scara scara = scara(scaraId, "Scara A");
        TenantUser tenant = user(userId, "locatar@asociatie.ro", Role.TENANT);

        when(scaraRepository.findById(scaraId)).thenReturn(Optional.of(scara));
        when(apartmentRepository.existsByScaraIdAndNumarApartamentIgnoreCase(scaraId, "12")).thenReturn(false);
        when(tenantUserRepository.findById(userId)).thenReturn(Optional.of(tenant));
        when(apartmentRepository.save(any(Apartment.class))).thenAnswer(inv -> {
            Apartment a = inv.getArgument(0);
            org.springframework.test.util.ReflectionTestUtils.setField(a, "id", aptId);
            return a;
        });

        ApartmentResponse response = apartmentService.create(new ApartmentRequest(scaraId, "12", 62.0, 3, userId));

        assertThat(response.userId()).isEqualTo(userId);
        assertThat(response.tenantEmail()).isEqualTo("locatar@asociatie.ro");
    }

    @Test
    void createThrowsConflictOnDuplicateApartmentInSameScara() {
        UUID scaraId = UUID.randomUUID();
        when(scaraRepository.findById(scaraId)).thenReturn(Optional.of(scara(scaraId, "Scara A")));
        when(apartmentRepository.existsByScaraIdAndNumarApartamentIgnoreCase(scaraId, "1")).thenReturn(true);

        assertThatThrownBy(() -> apartmentService.create(new ApartmentRequest(scaraId, "1", 50.0, 2, null)))
                .isInstanceOf(ConflictException.class);
        verify(apartmentRepository, never()).save(any());
    }

    @Test
    void createThrowsBadRequestWhenAssigningAdminUser() {
        UUID scaraId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        when(scaraRepository.findById(scaraId)).thenReturn(Optional.of(scara(scaraId, "Scara A")));
        when(apartmentRepository.existsByScaraIdAndNumarApartamentIgnoreCase(scaraId, "3")).thenReturn(false);
        when(tenantUserRepository.findById(adminId)).thenReturn(Optional.of(user(adminId, "admin@asociatie.ro", Role.ADMIN)));

        assertThatThrownBy(() -> apartmentService.create(new ApartmentRequest(scaraId, "3", 50.0, 1, adminId)))
                .isInstanceOf(BadRequestException.class);
        verify(apartmentRepository, never()).save(any());
    }

    @Test
    void createThrowsNotFoundWhenUserDoesNotExist() {
        UUID scaraId = UUID.randomUUID();
        UUID missingUserId = UUID.randomUUID();
        when(scaraRepository.findById(scaraId)).thenReturn(Optional.of(scara(scaraId, "Scara A")));
        when(apartmentRepository.existsByScaraIdAndNumarApartamentIgnoreCase(scaraId, "4")).thenReturn(false);
        when(tenantUserRepository.findById(missingUserId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> apartmentService.create(new ApartmentRequest(scaraId, "4", 50.0, 1, missingUserId)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void assignTenantAssignsAndUnassigns() {
        UUID aptId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Scara scara = scara(UUID.randomUUID(), "Scara A");
        TenantUser tenant = user(userId, "locatar@asociatie.ro", Role.TENANT);
        Apartment apartment = new Apartment(scara, "1", 52.5, 2, null);
        org.springframework.test.util.ReflectionTestUtils.setField(apartment, "id", aptId);

        when(apartmentRepository.findById(aptId)).thenReturn(Optional.of(apartment));
        when(tenantUserRepository.findById(userId)).thenReturn(Optional.of(tenant));
        when(apartmentRepository.save(apartment)).thenReturn(apartment);

        ApartmentResponse assigned = apartmentService.assignTenant(aptId, new AssignTenantRequest(userId));
        assertThat(assigned.userId()).isEqualTo(userId);
        assertThat(assigned.tenantEmail()).isEqualTo("locatar@asociatie.ro");

        ApartmentResponse unassigned = apartmentService.assignTenant(aptId, new AssignTenantRequest(null));
        assertThat(unassigned.userId()).isNull();
        assertThat(unassigned.tenantEmail()).isNull();
    }

    @Test
    void findAllDispatchesFilters() {
        UUID scaraId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(apartmentRepository.findByScaraIdAndUserId(scaraId, userId, ApartmentService.DEFAULT_SORT)).thenReturn(List.of());
        when(apartmentRepository.findByScaraId(scaraId, ApartmentService.DEFAULT_SORT)).thenReturn(List.of());
        when(apartmentRepository.findByUserId(userId, ApartmentService.DEFAULT_SORT)).thenReturn(List.of());
        when(apartmentRepository.findAll(ApartmentService.DEFAULT_SORT)).thenReturn(List.of());

        apartmentService.findAll(scaraId, userId);
        apartmentService.findAll(scaraId, null);
        apartmentService.findAll(null, userId);
        apartmentService.findAll(null, null);

        verify(apartmentRepository).findByScaraIdAndUserId(scaraId, userId, ApartmentService.DEFAULT_SORT);
        verify(apartmentRepository).findByScaraId(scaraId, ApartmentService.DEFAULT_SORT);
        verify(apartmentRepository).findByUserId(userId, ApartmentService.DEFAULT_SORT);
        verify(apartmentRepository).findAll(ApartmentService.DEFAULT_SORT);
    }

    private static Scara scara(UUID id, String denumire) {
        Scara s = new Scara(denumire);
        org.springframework.test.util.ReflectionTestUtils.setField(s, "id", id);
        return s;
    }

    private static TenantUser user(UUID id, String email, Role role) {
        TenantUser u = new TenantUser(email, "$2a$10$hash", role);
        org.springframework.test.util.ReflectionTestUtils.setField(u, "id", id);
        return u;
    }
}
