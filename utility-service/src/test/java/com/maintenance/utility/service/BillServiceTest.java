package com.maintenance.utility.service;

import com.maintenance.utility.dto.BillResponse;
import com.maintenance.utility.dto.CalculateBillsRequest;
import com.maintenance.utility.dto.CalculateBillsResponse;
import com.maintenance.utility.dto.PublishBillsRequest;
import com.maintenance.utility.entity.ApartmentRef;
import com.maintenance.utility.entity.Bill;
import com.maintenance.utility.entity.IndexLog;
import com.maintenance.utility.entity.Role;
import com.maintenance.utility.entity.ScaraRef;
import com.maintenance.utility.entity.UserRef;
import com.maintenance.utility.exception.ConflictException;
import com.maintenance.utility.exception.ForbiddenException;
import com.maintenance.utility.exception.ResourceNotFoundException;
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
class BillServiceTest {

    @Mock
    private BillRepository billRepository;

    @Mock
    private ApartmentRefRepository apartmentRefRepository;

    @Mock
    private IndexLogRepository indexLogRepository;

    private BillService service() {
        return new BillService(
                billRepository,
                apartmentRefRepository,
                indexLogRepository,
                new UtilityApartmentService(apartmentRefRepository)
        );
    }

    @Test
    void calculateComputesWithPreviousFirstAndMissingReadingsAndSkipsPublished() {
        AuthenticatedUser admin = new AuthenticatedUser(UUID.randomUUID(), "admin@asociatie.ro", Role.ADMIN);
        ScaraRef scara = new ScaraRef(UUID.randomUUID(), "Scara A");
        ApartmentRef apt1 = new ApartmentRef(UUID.randomUUID(), scara, "1", 52.5, 2,
                new UserRef(UUID.randomUUID(), "locatar@asociatie.ro", Role.TENANT));
        ApartmentRef apt2 = new ApartmentRef(UUID.randomUUID(), scara, "2", 65.0, 3, null);
        ApartmentRef apt3 = new ApartmentRef(UUID.randomUUID(), scara, "3", 40.0, 1, null);

        LocalDate monthStart = LocalDate.of(2026, 11, 1);
        LocalDate monthEnd = LocalDate.of(2026, 11, 30);

        when(apartmentRefRepository.findAll(UtilityApartmentService.APARTMENT_SORT))
                .thenReturn(List.of(apt1, apt2, apt3));

        // apt1: previous (10, 5) -> current (14, 7) => delta (4, 2) => 4*12.5 + 2*28 + 2*35 + 52.5*2.5 = 307.25
        when(indexLogRepository.findTopByApartmentIdAndDataTransmisieiBetweenOrderByDataTransmisieiDescIdDesc(
                apt1.getId(), monthStart, monthEnd))
                .thenReturn(Optional.of(new IndexLog(apt1, 14.0, 7.0, LocalDate.of(2026, 11, 15))));
        when(indexLogRepository.findTopByApartmentIdAndDataTransmisieiBeforeOrderByDataTransmisieiDescIdDesc(
                apt1.getId(), monthStart))
                .thenReturn(Optional.of(new IndexLog(apt1, 10.0, 5.0, LocalDate.of(2026, 10, 15))));
        when(billRepository.findByApartmentIdAndLunaFacturare(apt1.getId(), monthStart)).thenReturn(Optional.empty());

        // apt2: first reading (2, 1), existing draft updated => 2*12.5 + 1*28 + 3*35 + 65*2.5 = 320.50
        when(indexLogRepository.findTopByApartmentIdAndDataTransmisieiBetweenOrderByDataTransmisieiDescIdDesc(
                apt2.getId(), monthStart, monthEnd))
                .thenReturn(Optional.of(new IndexLog(apt2, 2.0, 1.0, LocalDate.of(2026, 11, 18))));
        when(indexLogRepository.findTopByApartmentIdAndDataTransmisieiBeforeOrderByDataTransmisieiDescIdDesc(
                apt2.getId(), monthStart))
                .thenReturn(Optional.empty());
        Bill existingDraft = new Bill(apt2, 100.0, monthStart, false);
        ReflectionTestUtils.setField(existingDraft, "id", UUID.randomUUID());
        when(billRepository.findByApartmentIdAndLunaFacturare(apt2.getId(), monthStart))
                .thenReturn(Optional.of(existingDraft));

        // apt3: missing reading, already published => skipped
        when(indexLogRepository.findTopByApartmentIdAndDataTransmisieiBetweenOrderByDataTransmisieiDescIdDesc(
                apt3.getId(), monthStart, monthEnd))
                .thenReturn(Optional.empty());
        Bill publishedBill = new Bill(apt3, 135.0, monthStart, true);
        ReflectionTestUtils.setField(publishedBill, "id", UUID.randomUUID());
        when(billRepository.findByApartmentIdAndLunaFacturare(apt3.getId(), monthStart))
                .thenReturn(Optional.of(publishedBill));

        when(billRepository.save(any(Bill.class))).thenAnswer(inv -> {
            Bill b = inv.getArgument(0);
            if (b.getId() == null) {
                ReflectionTestUtils.setField(b, "id", UUID.randomUUID());
            }
            return b;
        });

        CalculateBillsResponse result = service().calculate(admin,
                new CalculateBillsRequest("2026-11", null, null, null, null, null));

        assertThat(result.createdCount()).isEqualTo(1);
        assertThat(result.updatedCount()).isEqualTo(1);
        assertThat(result.skippedPublishedCount()).isEqualTo(1);
        assertThat(result.missingIndexApartmentCount()).isEqualTo(1);
        assertThat(result.bills()).extracting(BillResponse::valoareTotala)
                .containsExactly(307.25, 320.50, 135.0);
    }

    @Test
    void tenantCannotCalculatePublishOrDeleteBills() {
        AuthenticatedUser tenant = new AuthenticatedUser(UUID.randomUUID(), "locatar@asociatie.ro", Role.TENANT);

        assertThatThrownBy(() -> service().calculate(tenant, new CalculateBillsRequest("2026-11", null, null, null, null, null)))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service().publishMonth(tenant, new PublishBillsRequest("2026-11")))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service().delete(tenant, UUID.randomUUID()))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void tenantFindAllReturnsOnlyOwnPublishedBills() {
        UUID userId = UUID.randomUUID();
        AuthenticatedUser tenant = new AuthenticatedUser(userId, "locatar@asociatie.ro", Role.TENANT);
        when(billRepository.findByApartmentUserIdAndStatusTrimisaTrue(userId, BillService.DEFAULT_SORT))
                .thenReturn(List.of());

        service().findAll(tenant, null, null, false);

        verify(billRepository).findByApartmentUserIdAndStatusTrimisaTrue(userId, BillService.DEFAULT_SORT);
        verify(billRepository, never()).findAll(BillService.DEFAULT_SORT);
    }

    @Test
    void deleteThrowsConflictOnPublishedBill() {
        AuthenticatedUser admin = new AuthenticatedUser(UUID.randomUUID(), "admin@asociatie.ro", Role.ADMIN);
        UUID billId = UUID.randomUUID();
        ScaraRef scara = new ScaraRef(UUID.randomUUID(), "Scara A");
        ApartmentRef apt = new ApartmentRef(UUID.randomUUID(), scara, "1", 50.0, 2, null);
        Bill published = new Bill(apt, 200.0, LocalDate.of(2026, 11, 1), true);
        ReflectionTestUtils.setField(published, "id", billId);

        when(billRepository.findById(billId)).thenReturn(Optional.of(published));

        assertThatThrownBy(() -> service().delete(admin, billId))
                .isInstanceOf(ConflictException.class);
        verify(billRepository, never()).delete(any());
    }

    @Test
    void downloadRendersInvoiceAndHidesDraftFromTenant() {
        UUID userId = UUID.randomUUID();
        AuthenticatedUser tenant = new AuthenticatedUser(userId, "locatar@asociatie.ro", Role.TENANT);
        ScaraRef scara = new ScaraRef(UUID.randomUUID(), "Scara A");
        ApartmentRef apt = new ApartmentRef(UUID.randomUUID(), scara, "1", 52.5, 2,
                new UserRef(userId, "locatar@asociatie.ro", Role.TENANT));

        UUID draftId = UUID.randomUUID();
        Bill draft = new Bill(apt, 200.0, LocalDate.of(2026, 11, 1), false);
        ReflectionTestUtils.setField(draft, "id", draftId);
        when(billRepository.findById(draftId)).thenReturn(Optional.of(draft));

        assertThatThrownBy(() -> service().renderBillDocument(tenant, draftId))
                .isInstanceOf(ResourceNotFoundException.class);

        UUID pubId = UUID.randomUUID();
        Bill published = new Bill(apt, 307.25, LocalDate.of(2026, 11, 1), true);
        ReflectionTestUtils.setField(published, "id", pubId);
        when(billRepository.findById(pubId)).thenReturn(Optional.of(published));
        when(indexLogRepository.findTopByApartmentIdAndDataTransmisieiBetweenOrderByDataTransmisieiDescIdDesc(
                apt.getId(), LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)))
                .thenReturn(Optional.empty());

        BillService.DownloadableBill doc = service().renderBillDocument(tenant, pubId);
        assertThat(doc.filename()).isEqualTo("factura-Scara-A-Ap1-2026-11.txt");
        assertThat(doc.content()).contains("307.25 RON").contains("locatar@asociatie.ro");
    }
}
