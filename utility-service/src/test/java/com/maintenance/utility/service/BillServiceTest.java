package com.maintenance.utility.service;

import com.maintenance.utility.domain.BillCalculator;
import com.maintenance.utility.domain.BillReceiptFormatter;
import com.maintenance.utility.domain.BillReceiptFormatter.DownloadableBill;
import com.maintenance.utility.dto.BillDto;
import com.maintenance.utility.dto.CalculateBillsRequest;
import com.maintenance.utility.dto.CalculateBillsResponse;
import com.maintenance.utility.dto.PublishBillsRequest;
import com.maintenance.utility.entity.ApartmentRef;
import com.maintenance.utility.entity.Bill;
import com.maintenance.utility.entity.IndexLog;
import com.maintenance.utility.entity.Role;
import com.maintenance.utility.entity.BuildingRef;
import com.maintenance.utility.entity.EntranceRef;
import com.maintenance.utility.entity.UserRef;
import com.maintenance.utility.exception.ConflictException;
import com.maintenance.utility.exception.ForbiddenException;
import com.maintenance.utility.exception.ResourceNotFoundException;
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
class BillServiceTest {

    @Mock
    private BillRepository bills;

    @Mock
    private ApartmentRepository apartments;

    @Mock
    private IndexLogRepository logs;

    private BillService service() {
        return new BillService(
                bills,
                logs,
                new AccessGuard(apartments),
                new BillCalculator(),
                new BillReceiptFormatter()
        );
    }

    @Test
    void calculateCreatesUpdatesAndSkipsPublishedBills() {
        AuthenticatedUser admin = new AuthenticatedUser(UUID.randomUUID(), "admin@asociatie.ro", Role.ADMIN);
        EntranceRef entrance = entranceManagedBy(admin.id());
        ApartmentRef apt1 = new ApartmentRef(UUID.randomUUID(), entrance, "1", 52.5, 2,
                new UserRef(UUID.randomUUID(), "locatar@asociatie.ro", Role.TENANT));
        ApartmentRef apt2 = new ApartmentRef(UUID.randomUUID(), entrance, "2", 65.0, 3, null);
        ApartmentRef apt3 = new ApartmentRef(UUID.randomUUID(), entrance, "3", 40.0, 1, null);
        LocalDate monthStart = LocalDate.of(2026, 11, 1);

        when(apartments.findByEntranceBuildingAdminId(admin.id(), AccessGuard.APT_SORT)).thenReturn(List.of(apt1, apt2, apt3));
        when(logs.findByApartmentId(apt1.getId())).thenReturn(List.of(
                new IndexLog(apt1, 10.0, 5.0, LocalDate.of(2026, 10, 15)),
                new IndexLog(apt1, 14.0, 7.0, LocalDate.of(2026, 11, 15))
        ));
        when(bills.findForMonth(apt1.getId(), monthStart)).thenReturn(Optional.empty());

        when(logs.findByApartmentId(apt2.getId())).thenReturn(List.of(
                new IndexLog(apt2, 2.0, 1.0, LocalDate.of(2026, 11, 18))
        ));
        Bill draft = new Bill(apt2, 100.0, monthStart, false);
        ReflectionTestUtils.setField(draft, "id", UUID.randomUUID());
        when(bills.findForMonth(apt2.getId(), monthStart)).thenReturn(Optional.of(draft));

        when(logs.findByApartmentId(apt3.getId())).thenReturn(List.of());
        Bill published = new Bill(apt3, 135.0, monthStart, true);
        ReflectionTestUtils.setField(published, "id", UUID.randomUUID());
        when(bills.findForMonth(apt3.getId(), monthStart)).thenReturn(Optional.of(published));

        when(bills.save(any(Bill.class))).thenAnswer(inv -> {
            Bill b = inv.getArgument(0);
            if (b.getId() == null) {
                ReflectionTestUtils.setField(b, "id", UUID.randomUUID());
            }
            return b;
        });

        CalculateBillsResponse result = service().calculate(admin,
                new CalculateBillsRequest("2026-11", null, null, null, null, null));

        assertThat(result.created()).isEqualTo(1);
        assertThat(result.updated()).isEqualTo(1);
        assertThat(result.skipped()).isEqualTo(1);
        assertThat(result.missingReadings()).isEqualTo(1);
        assertThat(result.bills()).extracting(BillDto::totalAmount).containsExactly(307.25, 320.50, 135.0);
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
    @SuppressWarnings("unchecked")
    void tenantListQueriesBillsThroughSpecification() {
        AuthenticatedUser tenant = new AuthenticatedUser(UUID.randomUUID(), "locatar@asociatie.ro", Role.TENANT);
        when(bills.findAll(any(Specification.class), eq(BillService.SORT))).thenReturn(List.of());

        service().list(tenant, null, null, false);

        verify(bills).findAll(any(Specification.class), eq(BillService.SORT));
    }

    @Test
    void deleteRejectsPublishedBill() {
        AuthenticatedUser admin = new AuthenticatedUser(UUID.randomUUID(), "admin@asociatie.ro", Role.ADMIN);
        UUID billId = UUID.randomUUID();
        ApartmentRef apt = new ApartmentRef(UUID.randomUUID(), entranceManagedBy(admin.id()), "1", 50.0, 2, null);
        Bill published = new Bill(apt, 200.0, LocalDate.of(2026, 11, 1), true);
        ReflectionTestUtils.setField(published, "id", billId);

        when(bills.findById(billId)).thenReturn(Optional.of(published));

        assertThatThrownBy(() -> service().delete(admin, billId)).isInstanceOf(ConflictException.class);
        verify(bills, never()).delete(any(Bill.class));
    }

    @Test
    void downloadHidesDraftFromTenantAndFormatsPublishedReceipt() {
        UUID userId = UUID.randomUUID();
        AuthenticatedUser tenant = new AuthenticatedUser(userId, "locatar@asociatie.ro", Role.TENANT);
        ApartmentRef apt = new ApartmentRef(UUID.randomUUID(), entranceManagedBy(UUID.randomUUID()), "1", 52.5, 2,
                new UserRef(userId, "locatar@asociatie.ro", Role.TENANT));

        UUID draftId = UUID.randomUUID();
        Bill draft = new Bill(apt, 200.0, LocalDate.of(2026, 11, 1), false);
        ReflectionTestUtils.setField(draft, "id", draftId);
        when(bills.findById(draftId)).thenReturn(Optional.of(draft));

        assertThatThrownBy(() -> service().download(tenant, draftId)).isInstanceOf(ResourceNotFoundException.class);

        UUID pubId = UUID.randomUUID();
        Bill published = new Bill(apt, 307.25, LocalDate.of(2026, 11, 1), true);
        ReflectionTestUtils.setField(published, "id", pubId);
        when(bills.findById(pubId)).thenReturn(Optional.of(published));
        when(logs.findByApartmentId(apt.getId())).thenReturn(List.of());

        DownloadableBill doc = service().download(tenant, pubId);
        assertThat(doc.filename()).isEqualTo("bill-Entrance-A-Apt1-2026-11.txt");
        assertThat(doc.content()).contains("307.25 RON").contains("locatar@asociatie.ro");
    }

    @Test
    void calculateOnlyBillsApartmentsOfTheAdminsBuilding() {
        AuthenticatedUser adminA = new AuthenticatedUser(UUID.randomUUID(), "a@asociatie.ro", Role.ADMIN);
        ApartmentRef aptA = new ApartmentRef(UUID.randomUUID(), entranceManagedBy(adminA.id()), "1", 50.0, 2, null);
        LocalDate monthStart = LocalDate.of(2026, 11, 1);

        when(apartments.findByEntranceBuildingAdminId(adminA.id(), AccessGuard.APT_SORT)).thenReturn(List.of(aptA));
        when(logs.findByApartmentId(aptA.getId())).thenReturn(List.of());
        when(bills.findForMonth(aptA.getId(), monthStart)).thenReturn(Optional.empty());
        when(bills.save(any(Bill.class))).thenAnswer(inv -> inv.getArgument(0));

        CalculateBillsResponse result = service().calculate(adminA,
                new CalculateBillsRequest("2026-11", null, null, null, null, null));

        assertThat(result.created()).isEqualTo(1);
        verify(apartments, never()).findAll(any(org.springframework.data.domain.Sort.class));
    }

    @Test
    void publishMonthOnlyTouchesDraftsOfTheAdminsBuilding() {
        AuthenticatedUser adminA = new AuthenticatedUser(UUID.randomUUID(), "a@asociatie.ro", Role.ADMIN);
        when(bills.findDrafts(LocalDate.of(2026, 11, 1), adminA.id())).thenReturn(List.of());
        when(bills.saveAll(List.of())).thenReturn(List.of());

        service().publishMonth(adminA, new PublishBillsRequest("2026-11"));

        verify(bills).findDrafts(LocalDate.of(2026, 11, 1), adminA.id());
    }

    @Test
    void adminCannotTouchBillsOfAnotherBuilding() {
        AuthenticatedUser adminA = new AuthenticatedUser(UUID.randomUUID(), "a@asociatie.ro", Role.ADMIN);
        ApartmentRef aptB = new ApartmentRef(UUID.randomUUID(), entranceManagedBy(UUID.randomUUID()), "1", 50.0, 2, null);
        UUID draftId = UUID.randomUUID();
        Bill draftB = new Bill(aptB, 200.0, LocalDate.of(2026, 11, 1), false);
        ReflectionTestUtils.setField(draftB, "id", draftId);
        when(bills.findById(draftId)).thenReturn(Optional.of(draftB));

        assertThatThrownBy(() -> service().get(adminA, draftId)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service().download(adminA, draftId)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service().publishOne(adminA, draftId)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service().delete(adminA, draftId)).isInstanceOf(ResourceNotFoundException.class);
        verify(bills, never()).save(any(Bill.class));
        verify(bills, never()).delete(any(Bill.class));
    }

    @Test
    void adminCannotListBillsOfApartmentInAnotherBuilding() {
        AuthenticatedUser adminA = new AuthenticatedUser(UUID.randomUUID(), "a@asociatie.ro", Role.ADMIN);
        ApartmentRef aptB = new ApartmentRef(UUID.randomUUID(), entranceManagedBy(UUID.randomUUID()), "1", 50.0, 2, null);
        when(apartments.findById(aptB.getId())).thenReturn(Optional.of(aptB));

        assertThatThrownBy(() -> service().list(adminA, aptB.getId(), null, null))
                .isInstanceOf(ForbiddenException.class);
    }

    private static EntranceRef entranceManagedBy(UUID adminId) {
        return new EntranceRef(UUID.randomUUID(), "Entrance A", new BuildingRef(UUID.randomUUID(), adminId));
    }
}
