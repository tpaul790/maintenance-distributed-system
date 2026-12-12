package com.maintenance.utility.service;

import com.maintenance.utility.dto.IndexLogDto;
import com.maintenance.utility.dto.IndexLogRequest;
import com.maintenance.utility.entity.ApartmentRef;
import com.maintenance.utility.entity.Bill;
import com.maintenance.utility.entity.IndexLog;
import com.maintenance.utility.entity.Role;
import com.maintenance.utility.entity.BuildingRef;
import com.maintenance.utility.entity.EntranceRef;
import com.maintenance.utility.entity.UserRef;
import com.maintenance.utility.exception.BadRequestException;
import com.maintenance.utility.exception.ConflictException;
import com.maintenance.utility.exception.ForbiddenException;
import com.maintenance.utility.repository.ApartmentRepository;
import com.maintenance.utility.repository.BillRepository;
import com.maintenance.utility.repository.IndexLogRepository;
import com.maintenance.utility.security.AuthenticatedUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IndexLogServiceTest {

    @Mock
    private IndexLogRepository logs;

    @Mock
    private BillRepository bills;

    @Mock
    private ApartmentRepository apartments;

    private IndexLogService service() {
        return new IndexLogService(logs, bills, new AccessGuard(apartments));
    }

    @Test
    void tenantSubmitsReadingForOwnApartment() {
        UUID userId = UUID.randomUUID();
        UUID aptId = UUID.randomUUID();
        UUID logId = UUID.randomUUID();
        AuthenticatedUser tenant = new AuthenticatedUser(userId, "locatar@asociatie.ro", Role.TENANT);
        ApartmentRef apt = apartment(aptId, userId, "locatar@asociatie.ro");
        LocalDate date = LocalDate.of(2026, 11, 15);

        when(apartments.findById(aptId)).thenReturn(Optional.of(apt));
        when(bills.findForMonth(aptId, LocalDate.of(2026, 11, 1))).thenReturn(Optional.empty());
        when(logs.findByApartmentId(aptId)).thenReturn(List.of());
        when(logs.save(any(IndexLog.class))).thenAnswer(inv -> {
            IndexLog saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", logId);
            return saved;
        });

        IndexLogDto dto = service().create(tenant, new IndexLogRequest(aptId, 12.5, 6.0, date));

        assertThat(dto.id()).isEqualTo(logId);
        assertThat(dto.coldWaterIndex()).isEqualTo(12.5);
        assertThat(dto.hotWaterIndex()).isEqualTo(6.0);
    }

    @Test
    void tenantGetsForbiddenForAnotherApartment() {
        UUID tenantId = UUID.randomUUID();
        UUID aptId = UUID.randomUUID();
        AuthenticatedUser tenant = new AuthenticatedUser(tenantId, "locatar@asociatie.ro", Role.TENANT);
        ApartmentRef other = apartment(aptId, UUID.randomUUID(), "other@asociatie.ro");

        when(apartments.findById(aptId)).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> service().create(tenant, new IndexLogRequest(aptId, 10.0, 5.0, LocalDate.of(2026, 11, 15))))
                .isInstanceOf(ForbiddenException.class);
        verify(logs, never()).save(any());
    }

    @Test
    void rejectsDuplicateReadingInSameMonth() {
        UUID userId = UUID.randomUUID();
        UUID aptId = UUID.randomUUID();
        AuthenticatedUser tenant = new AuthenticatedUser(userId, "locatar@asociatie.ro", Role.TENANT);
        ApartmentRef apt = apartment(aptId, userId, "locatar@asociatie.ro");
        IndexLog existing = new IndexLog(apt, 10.0, 5.0, LocalDate.of(2026, 11, 5));
        ReflectionTestUtils.setField(existing, "id", UUID.randomUUID());

        when(apartments.findById(aptId)).thenReturn(Optional.of(apt));
        when(bills.findForMonth(aptId, LocalDate.of(2026, 11, 1))).thenReturn(Optional.empty());
        when(logs.findByApartmentId(aptId)).thenReturn(List.of(existing));

        assertThatThrownBy(() -> service().create(tenant, new IndexLogRequest(aptId, 14.0, 7.0, LocalDate.of(2026, 11, 15))))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void rejectsLowerIndexThanPreviousMonth() {
        UUID userId = UUID.randomUUID();
        UUID aptId = UUID.randomUUID();
        AuthenticatedUser tenant = new AuthenticatedUser(userId, "locatar@asociatie.ro", Role.TENANT);
        ApartmentRef apt = apartment(aptId, userId, "locatar@asociatie.ro");
        IndexLog oct = new IndexLog(apt, 20.0, 10.0, LocalDate.of(2026, 10, 15));
        ReflectionTestUtils.setField(oct, "id", UUID.randomUUID());

        when(apartments.findById(aptId)).thenReturn(Optional.of(apt));
        when(bills.findForMonth(aptId, LocalDate.of(2026, 11, 1))).thenReturn(Optional.empty());
        when(logs.findByApartmentId(aptId)).thenReturn(List.of(oct));

        assertThatThrownBy(() -> service().create(tenant, new IndexLogRequest(aptId, 18.0, 12.0, LocalDate.of(2026, 11, 15))))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void rejectsReadingWhenBillAlreadyPublished() {
        UUID userId = UUID.randomUUID();
        UUID aptId = UUID.randomUUID();
        AuthenticatedUser tenant = new AuthenticatedUser(userId, "locatar@asociatie.ro", Role.TENANT);
        ApartmentRef apt = apartment(aptId, userId, "locatar@asociatie.ro");
        Bill published = new Bill(apt, 200.0, LocalDate.of(2026, 11, 1), true);

        when(apartments.findById(aptId)).thenReturn(Optional.of(apt));
        when(bills.findForMonth(aptId, LocalDate.of(2026, 11, 1))).thenReturn(Optional.of(published));

        assertThatThrownBy(() -> service().create(tenant, new IndexLogRequest(aptId, 20.0, 10.0, LocalDate.of(2026, 11, 15))))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void tenantListUsesSpecificationFilter() {
        AuthenticatedUser tenant = new AuthenticatedUser(UUID.randomUUID(), "locatar@asociatie.ro", Role.TENANT);
        when(logs.findAll(any(Specification.class), eq(IndexLogService.SORT))).thenReturn(List.of());

        service().list(tenant, null, null);

        verify(logs).findAll(any(Specification.class), eq(IndexLogService.SORT));
    }

    private static ApartmentRef apartment(UUID aptId, UUID userId, String email) {
        EntranceRef entrance = new EntranceRef(UUID.randomUUID(), "Entrance A", new BuildingRef(UUID.randomUUID(), UUID.randomUUID()));
        UserRef user = userId != null ? new UserRef(userId, email, Role.TENANT) : null;
        return new ApartmentRef(aptId, entrance, "1", 52.5, 2, user);
    }

    @Test
    void adminCannotSubmitOrEditReadingsInAnotherBuilding() {
        AuthenticatedUser adminA = new AuthenticatedUser(UUID.randomUUID(), "a@asociatie.ro", Role.ADMIN);
        UUID aptId = UUID.randomUUID();
        ApartmentRef aptB = apartment(aptId, null, null);
        IndexLog logB = new IndexLog(aptB, 10.0, 5.0, LocalDate.of(2026, 11, 5));
        UUID logId = UUID.randomUUID();
        ReflectionTestUtils.setField(logB, "id", logId);

        when(apartments.findById(aptId)).thenReturn(Optional.of(aptB));
        when(logs.findById(logId)).thenReturn(Optional.of(logB));

        assertThatThrownBy(() -> service().create(adminA, new IndexLogRequest(aptId, 12.0, 6.0, LocalDate.of(2026, 11, 15))))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service().update(adminA, logId, new IndexLogRequest(aptId, 12.0, 6.0, LocalDate.of(2026, 11, 15))))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service().delete(adminA, logId)).isInstanceOf(ForbiddenException.class);
        verify(logs, never()).save(any());
        verify(logs, never()).delete(any(IndexLog.class));
    }
}
