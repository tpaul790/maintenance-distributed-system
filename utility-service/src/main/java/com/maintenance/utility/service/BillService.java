package com.maintenance.utility.service;

import com.maintenance.utility.dto.BillResponse;
import com.maintenance.utility.dto.CalculateBillsRequest;
import com.maintenance.utility.dto.CalculateBillsResponse;
import com.maintenance.utility.dto.PublishBillsRequest;
import com.maintenance.utility.dto.PublishBillsResponse;
import com.maintenance.utility.entity.ApartmentRef;
import com.maintenance.utility.entity.Bill;
import com.maintenance.utility.entity.IndexLog;
import com.maintenance.utility.exception.ConflictException;
import com.maintenance.utility.exception.ForbiddenException;
import com.maintenance.utility.exception.ResourceNotFoundException;
import com.maintenance.utility.repository.ApartmentRefRepository;
import com.maintenance.utility.repository.BillRepository;
import com.maintenance.utility.repository.IndexLogRepository;
import com.maintenance.utility.security.AuthenticatedUser;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class BillService {

    public static final double DEFAULT_PRET_APA_RECE = 12.50;
    public static final double DEFAULT_PRET_APA_CALDA = 28.00;
    public static final double DEFAULT_TAXA_PERSOANA = 35.00;
    public static final double DEFAULT_TAXA_SUPRAFATA = 2.50;

    public static final Sort DEFAULT_SORT = Sort.by(
            Sort.Order.desc("lunaFacturare"),
            Sort.Order.asc("apartment.scara.denumire"),
            Sort.Order.asc("apartment.numarApartament")
    );

    public record DownloadableBill(String filename, String content) {
    }

    private final BillRepository billRepository;
    private final ApartmentRefRepository apartmentRefRepository;
    private final IndexLogRepository indexLogRepository;
    private final UtilityApartmentService apartmentService;

    public BillService(
            BillRepository billRepository,
            ApartmentRefRepository apartmentRefRepository,
            IndexLogRepository indexLogRepository,
            UtilityApartmentService apartmentService
    ) {
        this.billRepository = billRepository;
        this.apartmentRefRepository = apartmentRefRepository;
        this.indexLogRepository = indexLogRepository;
        this.apartmentService = apartmentService;
    }

    @Transactional(readOnly = true)
    public List<BillResponse> findAll(AuthenticatedUser user, UUID apartmentId, String month, Boolean statusTrimisa) {
        LocalDate monthStart = (month != null && !month.isBlank())
                ? UtilityApartmentService.parseYearMonth(month.trim()).atDay(1)
                : null;

        if (user.isAdmin()) {
            List<Bill> bills;
            if (apartmentId != null && monthStart != null) {
                bills = billRepository.findByApartmentIdAndLunaFacturare(apartmentId, monthStart, DEFAULT_SORT);
            } else if (apartmentId != null) {
                bills = billRepository.findByApartmentId(apartmentId, DEFAULT_SORT);
            } else if (monthStart != null) {
                bills = billRepository.findByLunaFacturare(monthStart, DEFAULT_SORT);
            } else {
                bills = billRepository.findAll(DEFAULT_SORT);
            }
            return bills.stream()
                    .filter(b -> statusTrimisa == null || Boolean.TRUE.equals(b.getStatusTrimisa()) == statusTrimisa)
                    .map(BillResponse::from)
                    .toList();
        }

        List<Bill> tenantBills;
        if (apartmentId != null) {
            apartmentService.loadAccessibleApartment(user, apartmentId);
            tenantBills = monthStart != null
                    ? billRepository.findByApartmentIdAndLunaFacturareAndStatusTrimisaTrue(
                            apartmentId, monthStart, DEFAULT_SORT)
                    : billRepository.findByApartmentIdAndStatusTrimisaTrue(apartmentId, DEFAULT_SORT);
        } else {
            tenantBills = monthStart != null
                    ? billRepository.findByApartmentUserIdAndLunaFacturareAndStatusTrimisaTrue(
                            user.userId(), monthStart, DEFAULT_SORT)
                    : billRepository.findByApartmentUserIdAndStatusTrimisaTrue(user.userId(), DEFAULT_SORT);
        }
        return tenantBills.stream().map(BillResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public BillResponse findById(AuthenticatedUser user, UUID id) {
        return BillResponse.from(loadAccessibleBill(user, id));
    }

    @Transactional
    public CalculateBillsResponse calculate(AuthenticatedUser user, CalculateBillsRequest request) {
        assertAdmin(user);
        YearMonth ym = UtilityApartmentService.parseYearMonth(request.month().trim());
        LocalDate monthStart = ym.atDay(1);
        LocalDate monthEnd = ym.atEndOfMonth();

        double pretRece = request.pretApaRece() != null ? request.pretApaRece() : DEFAULT_PRET_APA_RECE;
        double pretCalda = request.pretApaCalda() != null ? request.pretApaCalda() : DEFAULT_PRET_APA_CALDA;
        double taxaPersoana = request.taxaPersoana() != null ? request.taxaPersoana() : DEFAULT_TAXA_PERSOANA;
        double taxaSuprafata = request.taxaSuprafata() != null ? request.taxaSuprafata() : DEFAULT_TAXA_SUPRAFATA;
        boolean recalculateDrafts = request.recalculateDrafts() == null || request.recalculateDrafts();

        List<ApartmentRef> apartments = apartmentRefRepository.findAll(UtilityApartmentService.APARTMENT_SORT);
        int createdCount = 0;
        int updatedCount = 0;
        int skippedPublishedCount = 0;
        int missingIndexCount = 0;
        List<BillResponse> resultBills = new ArrayList<>();

        for (ApartmentRef apt : apartments) {
            Optional<IndexLog> currentOpt = indexLogRepository
                    .findTopByApartmentIdAndDataTransmisieiBetweenOrderByDataTransmisieiDescIdDesc(
                            apt.getId(), monthStart, monthEnd);

            double consumRece = 0.0;
            double consumCalda = 0.0;
            if (currentOpt.isPresent()) {
                IndexLog curr = currentOpt.get();
                Optional<IndexLog> prevOpt = indexLogRepository
                        .findTopByApartmentIdAndDataTransmisieiBeforeOrderByDataTransmisieiDescIdDesc(
                                apt.getId(), monthStart);
                consumRece = prevOpt.map(p -> Math.max(0.0, curr.getIndexApaRece() - p.getIndexApaRece()))
                        .orElse(curr.getIndexApaRece());
                consumCalda = prevOpt.map(p -> Math.max(0.0, curr.getIndexApaCalda() - p.getIndexApaCalda()))
                        .orElse(curr.getIndexApaCalda());
            } else {
                missingIndexCount++;
            }

            double rawTotal = consumRece * pretRece
                    + consumCalda * pretCalda
                    + apt.getNumarPersoane() * taxaPersoana
                    + apt.getSuprafataUtila() * taxaSuprafata;
            double total = Math.round(rawTotal * 100.0) / 100.0;

            Optional<Bill> existingOpt = billRepository.findByApartmentIdAndLunaFacturare(apt.getId(), monthStart);
            if (existingOpt.isPresent()) {
                Bill existing = existingOpt.get();
                if (Boolean.TRUE.equals(existing.getStatusTrimisa())) {
                    skippedPublishedCount++;
                    resultBills.add(BillResponse.from(existing));
                } else if (recalculateDrafts) {
                    existing.setValoareTotala(total);
                    resultBills.add(BillResponse.from(billRepository.save(existing)));
                    updatedCount++;
                } else {
                    resultBills.add(BillResponse.from(existing));
                }
            } else {
                Bill created = billRepository.save(new Bill(apt, total, monthStart, false));
                resultBills.add(BillResponse.from(created));
                createdCount++;
            }
        }

        return new CalculateBillsResponse(
                ym.toString(),
                createdCount,
                updatedCount,
                skippedPublishedCount,
                missingIndexCount,
                resultBills
        );
    }

    @Transactional
    public PublishBillsResponse publishMonth(AuthenticatedUser user, PublishBillsRequest request) {
        assertAdmin(user);
        YearMonth ym = UtilityApartmentService.parseYearMonth(request.month().trim());
        List<Bill> drafts = billRepository.findByLunaFacturareAndStatusTrimisaFalse(ym.atDay(1));
        drafts.forEach(b -> b.setStatusTrimisa(true));
        List<Bill> saved = billRepository.saveAll(drafts);
        return new PublishBillsResponse(
                ym.toString(),
                saved.size(),
                saved.stream().map(BillResponse::from).toList()
        );
    }

    @Transactional
    public BillResponse publishOne(AuthenticatedUser user, UUID id) {
        assertAdmin(user);
        Bill bill = loadBill(id);
        bill.setStatusTrimisa(true);
        return BillResponse.from(billRepository.save(bill));
    }

    @Transactional
    public void delete(AuthenticatedUser user, UUID id) {
        assertAdmin(user);
        Bill bill = loadBill(id);
        if (Boolean.TRUE.equals(bill.getStatusTrimisa())) {
            throw new ConflictException("Cannot delete a published bill");
        }
        billRepository.delete(bill);
        billRepository.flush();
    }

    @Transactional(readOnly = true)
    public DownloadableBill renderBillDocument(AuthenticatedUser user, UUID id) {
        Bill bill = loadAccessibleBill(user, id);
        ApartmentRef apt = bill.getApartment();
        YearMonth ym = YearMonth.from(bill.getLunaFacturare());
        LocalDate monthStart = ym.atDay(1);
        LocalDate monthEnd = ym.atEndOfMonth();

        Optional<IndexLog> currentOpt = indexLogRepository
                .findTopByApartmentIdAndDataTransmisieiBetweenOrderByDataTransmisieiDescIdDesc(
                        apt.getId(), monthStart, monthEnd);
        Optional<IndexLog> prevOpt = indexLogRepository
                .findTopByApartmentIdAndDataTransmisieiBeforeOrderByDataTransmisieiDescIdDesc(
                        apt.getId(), monthStart);

        String scaraSlug = apt.getScara().getDenumire().replaceAll("[^A-Za-z0-9_-]+", "-");
        String aptSlug = apt.getNumarApartament().replaceAll("[^A-Za-z0-9_-]+", "-");
        String filename = String.format("factura-%s-Ap%s-%s.txt", scaraSlug, aptSlug, ym);

        String tenantEmail = apt.getUser() != null ? apt.getUser().getEmail() : "Neasociat";
        String statusLabel = Boolean.TRUE.equals(bill.getStatusTrimisa()) ? "PUBLICATA" : "CIORNA (NEPUBLICATA)";

        StringBuilder sb = new StringBuilder();
        sb.append("============================================================\n");
        sb.append("              FACTURA DE INTRETINERE\n");
        sb.append("============================================================\n");
        sb.append(String.format(Locale.US, "ID Factura       : %s%n", bill.getId()));
        sb.append(String.format(Locale.US, "Luna facturare   : %s (%s)%n", ym, bill.getLunaFacturare()));
        sb.append(String.format(Locale.US, "Status           : %s%n", statusLabel));
        sb.append("------------------------------------------------------------\n");
        sb.append(String.format(Locale.US, "Scara            : %s%n", apt.getScara().getDenumire()));
        sb.append(String.format(Locale.US, "Apartament       : %s%n", apt.getNumarApartament()));
        sb.append(String.format(Locale.US, "Locatar          : %s%n", tenantEmail));
        sb.append(String.format(Locale.US, "Suprafata utila  : %.2f mp%n", apt.getSuprafataUtila()));
        sb.append(String.format(Locale.US, "Numar persoane   : %d%n", apt.getNumarPersoane()));
        sb.append("------------------------------------------------------------\n");
        if (currentOpt.isPresent()) {
            IndexLog curr = currentOpt.get();
            sb.append(String.format(Locale.US, "Index curent (%s): Apa Rece %.2f | Apa Calda %.2f%n",
                    curr.getDataTransmisiei(), curr.getIndexApaRece(), curr.getIndexApaCalda()));
            prevOpt.ifPresent(prev -> sb.append(String.format(
                    Locale.US, "Index anterior (%s): Apa Rece %.2f | Apa Calda %.2f%n",
                    prev.getDataTransmisiei(), prev.getIndexApaRece(), prev.getIndexApaCalda())));
        } else {
            sb.append("Index transmis   : Nu exista citire inregistrata pentru aceasta luna\n");
        }
        sb.append("------------------------------------------------------------\n");
        sb.append(String.format(Locale.US, "TOTAL DE PLATA   : %.2f RON%n", bill.getValoareTotala()));
        sb.append("============================================================\n");

        return new DownloadableBill(filename, sb.toString());
    }

    private Bill loadBill(UUID id) {
        return billRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found: " + id));
    }

    private Bill loadAccessibleBill(AuthenticatedUser user, UUID id) {
        Bill bill = loadBill(id);
        if (!user.isAdmin()) {
            apartmentService.assertApartmentAccess(user, bill.getApartment());
            if (!Boolean.TRUE.equals(bill.getStatusTrimisa())) {
                throw new ResourceNotFoundException("Bill not found: " + id);
            }
        }
        return bill;
    }

    private static void assertAdmin(AuthenticatedUser user) {
        if (!user.isAdmin()) {
            throw new ForbiddenException("Only administrators can perform this action");
        }
    }
}
