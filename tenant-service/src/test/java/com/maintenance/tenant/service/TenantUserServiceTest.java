package com.maintenance.tenant.service;

import com.maintenance.tenant.dto.CreateTenantRequest;
import com.maintenance.tenant.dto.TenantResponse;
import com.maintenance.tenant.dto.UpdateTenantRequest;
import com.maintenance.tenant.entity.Apartment;
import com.maintenance.tenant.entity.Role;
import com.maintenance.tenant.entity.Scara;
import com.maintenance.tenant.entity.TenantUser;
import com.maintenance.tenant.exception.ConflictException;
import com.maintenance.tenant.exception.ResourceNotFoundException;
import com.maintenance.tenant.repository.ApartmentRepository;
import com.maintenance.tenant.repository.TenantUserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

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
class TenantUserServiceTest {

    @Mock
    private TenantUserRepository tenantUserRepository;

    @Mock
    private ApartmentRepository apartmentRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private TenantUserService tenantUserService;

    @Test
    void findAllReturnsOnlyTenantsWithGroupedApartments() {
        UUID u1Id = UUID.randomUUID();
        UUID u2Id = UUID.randomUUID();
        TenantUser u1 = tenant(u1Id, "a@asociatie.ro", "h1");
        TenantUser u2 = tenant(u2Id, "b@asociatie.ro", "h2");

        Scara scara = new Scara("Scara A");
        ReflectionTestUtils.setField(scara, "id", UUID.randomUUID());
        Apartment apt = new Apartment(scara, "1", 52.5, 2, u1);
        ReflectionTestUtils.setField(apt, "id", UUID.randomUUID());

        when(tenantUserRepository.findByRoleOrderByEmailAsc(Role.TENANT)).thenReturn(List.of(u1, u2));
        when(apartmentRepository.findByUserIdIn(List.of(u1Id, u2Id), ApartmentService.DEFAULT_SORT))
                .thenReturn(List.of(apt));

        List<TenantResponse> result = tenantUserService.findAll();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).email()).isEqualTo("a@asociatie.ro");
        assertThat(result.get(0).role()).isEqualTo("TENANT");
        assertThat(result.get(0).apartments()).hasSize(1);
        assertThat(result.get(0).apartments().get(0).numarApartament()).isEqualTo("1");
        assertThat(result.get(1).email()).isEqualTo("b@asociatie.ro");
        assertThat(result.get(1).apartments()).isEmpty();
    }

    @Test
    void createEncodesPasswordAndSetsTenantRole() {
        UUID newId = UUID.randomUUID();
        when(tenantUserRepository.existsByEmailIgnoreCase("new.locatar@asociatie.ro")).thenReturn(false);
        when(passwordEncoder.encode("Secret123!")).thenReturn("$2a$10$encoded");
        when(tenantUserRepository.save(any(TenantUser.class))).thenAnswer(inv -> {
            TenantUser saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", newId);
            return saved;
        });

        TenantResponse response = tenantUserService.create(
                new CreateTenantRequest("  New.Locatar@Asociatie.ro ", "Secret123!")
        );

        ArgumentCaptor<TenantUser> captor = ArgumentCaptor.forClass(TenantUser.class);
        verify(tenantUserRepository).save(captor.capture());
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("$2a$10$encoded");
        assertThat(captor.getValue().getRole()).isEqualTo(Role.TENANT);
        assertThat(response.id()).isEqualTo(newId);
        assertThat(response.email()).isEqualTo("new.locatar@asociatie.ro");
        assertThat(response.role()).isEqualTo("TENANT");
        assertThat(response.apartments()).isEmpty();
    }

    @Test
    void createThrowsConflictOnDuplicateEmail() {
        when(tenantUserRepository.existsByEmailIgnoreCase("locatar@asociatie.ro")).thenReturn(true);

        assertThatThrownBy(() -> tenantUserService.create(new CreateTenantRequest("locatar@asociatie.ro", "Secret123!")))
                .isInstanceOf(ConflictException.class);
        verify(tenantUserRepository, never()).save(any());
    }

    @Test
    void updateWithNullPasswordPreservesExistingHash() {
        UUID id = UUID.randomUUID();
        TenantUser existing = tenant(id, "old@asociatie.ro", "$2a$10$keep");
        when(tenantUserRepository.findByIdAndRole(id, Role.TENANT)).thenReturn(Optional.of(existing));
        when(tenantUserRepository.existsByEmailIgnoreCaseAndIdNot("new@asociatie.ro", id)).thenReturn(false);
        when(tenantUserRepository.save(existing)).thenReturn(existing);
        when(apartmentRepository.findByUserId(id, ApartmentService.DEFAULT_SORT)).thenReturn(List.of());

        TenantResponse response = tenantUserService.update(id, new UpdateTenantRequest("New@Asociatie.ro", null));

        assertThat(existing.getPasswordHash()).isEqualTo("$2a$10$keep");
        assertThat(response.email()).isEqualTo("new@asociatie.ro");
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void updateWithPasswordReEncodesHash() {
        UUID id = UUID.randomUUID();
        TenantUser existing = tenant(id, "old@asociatie.ro", "$2a$10$old");
        when(tenantUserRepository.findByIdAndRole(id, Role.TENANT)).thenReturn(Optional.of(existing));
        when(tenantUserRepository.existsByEmailIgnoreCaseAndIdNot("old@asociatie.ro", id)).thenReturn(false);
        when(passwordEncoder.encode("NewSecret1!")).thenReturn("$2a$10$newHash");
        when(tenantUserRepository.save(existing)).thenReturn(existing);
        when(apartmentRepository.findByUserId(id, ApartmentService.DEFAULT_SORT)).thenReturn(List.of());

        tenantUserService.update(id, new UpdateTenantRequest("old@asociatie.ro", "NewSecret1!"));

        assertThat(existing.getPasswordHash()).isEqualTo("$2a$10$newHash");
    }

    @Test
    void findByIdThrowsNotFoundForAdminOrMissingUser() {
        UUID adminId = UUID.randomUUID();
        when(tenantUserRepository.findByIdAndRole(adminId, Role.TENANT)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> tenantUserService.findById(adminId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteThrowsConflictWhileAssignedToApartment() {
        UUID id = UUID.randomUUID();
        when(tenantUserRepository.findByIdAndRole(id, Role.TENANT))
                .thenReturn(Optional.of(tenant(id, "locatar@asociatie.ro", "hash")));
        when(apartmentRepository.existsByUserId(id)).thenReturn(true);

        assertThatThrownBy(() -> tenantUserService.delete(id))
                .isInstanceOf(ConflictException.class);
        verify(tenantUserRepository, never()).delete(any());
    }

    private static TenantUser tenant(UUID id, String email, String hash) {
        TenantUser u = new TenantUser(email, hash, Role.TENANT);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }
}
