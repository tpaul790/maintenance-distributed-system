package com.maintenance.tenant.service;

import com.maintenance.tenant.client.AuthClient;
import com.maintenance.tenant.entity.Apartment;
import com.maintenance.tenant.entity.Building;
import com.maintenance.tenant.entity.UserRef;
import com.maintenance.tenant.exception.ApartmentNotFoundException;
import com.maintenance.tenant.exception.ApartmentOccupiedException;
import com.maintenance.tenant.repository.ApartmentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApartmentServiceTest {

    private final UUID adminId = UUID.randomUUID();
    private final UUID buildingId = UUID.randomUUID();

    @Mock
    private ApartmentRepository apartments;

    @Mock
    private BuildingService buildings;

    @Mock
    private EntranceService entrances;

    @Mock
    private AuthClient authClient;

    private ApartmentService service() {
        Building building = mock(Building.class);
        when(building.getId()).thenReturn(buildingId);
        when(buildings.getBuildingByAdminId(adminId)).thenReturn(building);
        return new ApartmentService(apartments, buildings, entrances, authClient);
    }

    private Apartment apartment() {
        return new Apartment(UUID.randomUUID(), "001", 50.0, 2);
    }

    @Test
    void assignsTenantToVacantApartment() {
        Apartment apt = apartment();
        UUID tenantId = UUID.randomUUID();
        UserRef tenant = mock(UserRef.class);
        when(apartments.findByIdAndBuildingId(apt.getId(), buildingId)).thenReturn(Optional.of(apt));
        when(authClient.findOrCreateTenant("john.doe@outlook.com")).thenReturn(tenantId);
        when(apartments.findUserById(tenantId)).thenReturn(Optional.of(tenant));

        Apartment result = service().assignTenant(adminId, apt.getId(), " john.doe@outlook.com ");

        assertThat(result.getUser()).isSameAs(tenant);
    }

    @Test
    void rejectsAssignWhenApartmentIsOccupied() {
        Apartment apt = apartment();
        apt.setUser(mock(UserRef.class));
        when(apartments.findByIdAndBuildingId(apt.getId(), buildingId)).thenReturn(Optional.of(apt));

        assertThatThrownBy(() -> service().assignTenant(adminId, apt.getId(), "x@y.ro"))
                .isInstanceOf(ApartmentOccupiedException.class);
        verify(authClient, never()).findOrCreateTenant(anyString());
    }

    @Test
    void rejectsAssignForApartmentOutsideAdminBuilding() {
        UUID foreignAptId = UUID.randomUUID();
        when(apartments.findByIdAndBuildingId(foreignAptId, buildingId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().assignTenant(adminId, foreignAptId, "x@y.ro"))
                .isInstanceOf(ApartmentNotFoundException.class);
        verify(authClient, never()).findOrCreateTenant(anyString());
    }

    @Test
    void evictClearsTenant() {
        Apartment apt = apartment();
        apt.setUser(mock(UserRef.class));
        when(apartments.findByIdAndBuildingId(apt.getId(), buildingId)).thenReturn(Optional.of(apt));

        assertThat(service().evictTenant(adminId, apt.getId()).getUser()).isNull();
    }

    @Test
    void evictRejectsApartmentOutsideAdminBuilding() {
        UUID foreignAptId = UUID.randomUUID();
        when(apartments.findByIdAndBuildingId(foreignAptId, buildingId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().evictTenant(adminId, foreignAptId))
                .isInstanceOf(ApartmentNotFoundException.class);
    }
}
