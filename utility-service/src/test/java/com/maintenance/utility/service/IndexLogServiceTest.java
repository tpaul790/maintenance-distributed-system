package com.maintenance.utility.service;

import com.maintenance.utility.dto.IndexLogRequest;
import com.maintenance.utility.dto.IndexLogResponse;
import com.maintenance.utility.entity.ApartmentRef;
import com.maintenance.utility.entity.IndexLog;
import com.maintenance.utility.entity.Role;
import com.maintenance.utility.entity.ScaraRef;
import com.maintenance.utility.entity.UserRef;
import com.maintenance.utility.exception.BadRequestException;
import com.maintenance.utility.exception.ConflictException;
import com.maintenance.utility.exception.ForbiddenException;
import com.maintenance.utility.repository.ApartmentRefRepository;
import com.maintenance.utility.repository.BillRepository;
import com.maintenance.utility.repository.IndexLogRepository;
import com.maintenance.utility.security.AuthenticatedUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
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
class IndexLogServiceTest {

    @Mock
    private IndexLogRepository indexLogRepository;

    @Mock
    private BillRepository billRepository;

    @Mock
    private ApartmentRefRepository apartmentRefRepository;

    private IndexLogService service() {
        return new IndexLogService(
                indexLogRepository,
                billRepository,
                new UtilityApartmentService(apartmentRefRepository)
        );
    }

    @Test
    void tenantCanSubmitReadingForOwnApartment() {
        UUID userId = UUID.randomUUID();
        UUID aptId = UUID.randomUUID();
        UUID logId = UUID.randomUUID();
        AuthenticatedUser tenant = new AuthenticatedUser(userId, "locatar@asociatie.ro", Role.TENANT);
        ApartmentRef apt = apartment(aptId, userId, "locatar@asociatie.ro");
        LocalDate date = LocalDate.of(2026, 11, 15);

        when(apartmentRefRepository.findById(aptId)).thenReturn(Optional.of(apt));
        when(billRepository.existsByApartmentIdAndLunaFacturareAndStatusTrimisaTrue(aptId, LocalDate.of(2026, 11, 1)))
                .thenReturn(false);
        when(indexLogRepository.existsByApartmentIdAndDataTransmisieiBetween(
                aptId, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30))).thenReturn(false);
        when(indexLogRepository.findTopByApartmentIdAndDataTransmisieiBeforeOrderByDataTransmisieiDescIdDesc(aptId, date))
                .thenReturn(Optional.empty());
        when(indexLogRepository.save(any(IndexLog.class))).thenAnswer(inv -> {
            IndexLog saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", logId);
            return saved;
        });

        IndexLogResponse response = service().create(tenant, new IndexLogRequest(aptId, 12.5, 6.0, date));

        assertThat(response.id()).isEqualTo(logId);
        assertThat(response.apartmentId()).isEqualTo(aptId);
        assertThat(response.indexApaRece()).isEqualTo(12.5);
        assertThat(response.indexApaCalda()).isEqualTo(6.0);
    }

    @Test
    void tenantGetsForbiddenForAnotherApartment() {
        UUID tenantId = UUID.randomUUID();
        UUID otherUserId = UUID.randomUUID();
        UUID aptId = UUID.randomUUID();
        AuthenticatedUser tenant = new AuthenticatedUser(tenantId, "locatar@asociatie.ro", Role.TENANT);
        ApartmentRef otherApt = apartment(aptId, otherUserId, "alt@asociatie.ro");

        when(apartmentRefRepository.findById(aptId)).thenReturn(Optional.of(otherApt));

        assertThatThrownBy(() -> service().create(tenant, new IndexLogRequest(aptId, 10.0, 5.0, LocalDate.of(2026, 11, 15))))
                .isInstanceOf(ForbiddenException.class);
        verify(indexLogRepository, never()).save(any());
    }

    @Test
    void createThrowsConflictOnDuplicateMonthReading() {
        UUID userId = UUID.randomUUID();
        UUID aptId = UUID.randomUUID();
        AuthenticatedUser tenant = new AuthenticatedUser(userId, "locatar@asociatie.ro", Role.TENANT);
        ApartmentRef apt = apartment(aptId, userId, "locatar@asociatie.ro");

        when(apartmentRefRepository.findById(aptId)).thenReturn(Optional.of(apt));
        when(billRepository.existsByApartmentIdAndLunaFacturareAndStatusTrimisaTrue(aptId, LocalDate.of(2026, 11, 1)))
                .thenReturn(false);
        when(indexLogRepository.existsByApartmentIdAndDataTransmisieiBetween(
                aptId, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30))).thenReturn(true);

        assertThatThrownBy(() -> service().create(tenant, new IndexLogRequest(aptId, 14.0, 7.0, LocalDate.of(2026, 11, 15))))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void createThrowsBadRequestWhenIndexLowerThanPrevious() {
        UUID userId = UUID.randomUUID();
        UUID aptId = UUID.randomUUID();
        AuthenticatedUser tenant = new AuthenticatedUser(userId, "locatar@asociatie.ro", Role.TENANT);
        ApartmentRef apt = apartment(aptId, userId, "locatar@asociatie.ro");
        LocalDate date = LocalDate.of(2026, 11, 15);
        IndexLog previous = new IndexLog(apt, 20.0, 10.0, LocalDate.of(2026, 10, 15));

        when(apartmentRefRepository.findById(aptId)).thenReturn(Optional.of(apt));
        when(billRepository.existsByApartmentIdAndLunaFacturareAndStatusTrimisaTrue(aptId, LocalDate.of(2026, 11, 1)))
                .thenReturn(false);
        when(indexLogRepository.existsByApartmentIdAndDataTransmisieiBetween(
                aptId, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30))).thenReturn(false);
        when(indexLogRepository.findTopByApartmentIdAndDataTransmisieiBeforeOrderByDataTransmisieiDescIdDesc(aptId, date))
                .thenReturn(Optional.of(previous));

        assertThatThrownBy(() -> service().create(tenant, new IndexLogRequest(aptId, 18.0, 12.0, date)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void createThrowsConflictWhenBillAlreadyPublished() {
        UUID userId = UUID.randomUUID();
        UUID aptId = UUID.randomUUID();
        AuthenticatedUser tenant = new AuthenticatedUser(userId, "locatar@asociatie.ro", Role.TENANT);
        ApartmentRef apt = apartment(aptId, userId, "locatar@asociatie.ro");

        when(apartmentRefRepository.findById(aptId)).thenReturn(Optional.of(apt));
        when(billRepository.existsByApartmentIdAndLunaFacturareAndStatusTrimisaTrue(aptId, LocalDate.of(2026, 11, 1)))
                .thenReturn(true);

        assertThatThrownBy(() -> service().create(tenant, new IndexLogRequest(aptId, 20.0, 10.0, LocalDate.of(2026, 11, 15))))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void tenantFindAllQueriesOnlyOwnApartments() {
        UUID userId = UUID.randomUUID();
        AuthenticatedUser tenant = new AuthenticatedUser(userId, "locatar@asociatie.ro", Role.TENANT);
        when(indexLogRepository.findByApartmentUserId(userId, IndexLogService.DEFAULT_SORT)).thenReturn(List.of());

        service().findAll(tenant, null, null);

        verify(indexLogRepository).findByApartmentUserId(userId, IndexLogService.DEFAULT_SORT);
        verify(indexLogRepository, never()).findAll(IndexLogService.DEFAULT_SORT);
    }

    private static ApartmentRef apartment(UUID aptId, UUID userId, String email) {
        ScaraRef scara = new ScaraRef(UUID.randomUUID(), "Scara A");
        UserRef user = userId != null ? new UserRef(userId, email, Role.TENANT) : null;
        return new ApartmentRef(aptId, scara, "1", 52.5, 2, user);
    }
}
