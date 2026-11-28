package com.maintenance.utility.service;

import com.maintenance.utility.dto.IndexLogRequest;
import com.maintenance.utility.dto.IndexLogResponse;
import com.maintenance.utility.entity.ApartmentRef;
import com.maintenance.utility.entity.IndexLog;
import com.maintenance.utility.exception.BadRequestException;
import com.maintenance.utility.exception.ConflictException;
import com.maintenance.utility.exception.ResourceNotFoundException;
import com.maintenance.utility.repository.BillRepository;
import com.maintenance.utility.repository.IndexLogRepository;
import com.maintenance.utility.security.AuthenticatedUser;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class IndexLogService {

    public static final Sort DEFAULT_SORT = Sort.by(
            Sort.Order.desc("dataTransmisiei"),
            Sort.Order.asc("apartment.scara.denumire"),
            Sort.Order.asc("apartment.numarApartament")
    );

    private final IndexLogRepository indexLogRepository;
    private final BillRepository billRepository;
    private final UtilityApartmentService apartmentService;

    public IndexLogService(
            IndexLogRepository indexLogRepository,
            BillRepository billRepository,
            UtilityApartmentService apartmentService
    ) {
        this.indexLogRepository = indexLogRepository;
        this.billRepository = billRepository;
        this.apartmentService = apartmentService;
    }

    @Transactional(readOnly = true)
    public List<IndexLogResponse> findAll(AuthenticatedUser user, UUID apartmentId, String month) {
        YearMonth ym = (month != null && !month.isBlank())
                ? UtilityApartmentService.parseYearMonth(month.trim())
                : null;

        List<IndexLog> logs;
        if (apartmentId != null) {
            apartmentService.loadAccessibleApartment(user, apartmentId);
            logs = ym != null
                    ? indexLogRepository.findByApartmentIdAndDataTransmisieiBetween(
                            apartmentId, ym.atDay(1), ym.atEndOfMonth(), DEFAULT_SORT)
                    : indexLogRepository.findByApartmentId(apartmentId, DEFAULT_SORT);
        } else if (user.isAdmin()) {
            logs = ym != null
                    ? indexLogRepository.findByDataTransmisieiBetween(ym.atDay(1), ym.atEndOfMonth(), DEFAULT_SORT)
                    : indexLogRepository.findAll(DEFAULT_SORT);
        } else {
            logs = ym != null
                    ? indexLogRepository.findByApartmentUserIdAndDataTransmisieiBetween(
                            user.userId(), ym.atDay(1), ym.atEndOfMonth(), DEFAULT_SORT)
                    : indexLogRepository.findByApartmentUserId(user.userId(), DEFAULT_SORT);
        }
        return logs.stream().map(IndexLogResponse::from).toList();
    }

    @Transactional
    public IndexLogResponse create(AuthenticatedUser user, IndexLogRequest request) {
        ApartmentRef apartment = apartmentService.loadAccessibleApartment(user, request.apartmentId());
        LocalDate date = request.dataTransmisiei() != null ? request.dataTransmisiei() : LocalDate.now();
        YearMonth ym = YearMonth.from(date);
        LocalDate monthStart = ym.atDay(1);
        LocalDate monthEnd = ym.atEndOfMonth();

        ensureNoPublishedBill(apartment.getId(), monthStart, "submit reading");
        if (indexLogRepository.existsByApartmentIdAndDataTransmisieiBetween(apartment.getId(), monthStart, monthEnd)) {
            throw new ConflictException("An index reading already exists for this apartment in " + ym);
        }

        Optional<IndexLog> prev = indexLogRepository
                .findTopByApartmentIdAndDataTransmisieiBeforeOrderByDataTransmisieiDescIdDesc(apartment.getId(), date);
        validateMonotonic(request, prev.orElse(null));

        IndexLog saved = indexLogRepository.save(
                new IndexLog(apartment, request.indexApaRece(), request.indexApaCalda(), date)
        );
        return IndexLogResponse.from(saved);
    }

    @Transactional
    public IndexLogResponse update(AuthenticatedUser user, UUID id, IndexLogRequest request) {
        IndexLog existing = loadLog(id);
        apartmentService.assertApartmentAccess(user, existing.getApartment());
        ApartmentRef targetApartment = apartmentService.loadAccessibleApartment(user, request.apartmentId());

        LocalDate date = request.dataTransmisiei() != null ? request.dataTransmisiei() : LocalDate.now();
        YearMonth oldYm = YearMonth.from(existing.getDataTransmisiei());
        YearMonth newYm = YearMonth.from(date);

        ensureNoPublishedBill(existing.getApartment().getId(), oldYm.atDay(1), "modify reading");
        ensureNoPublishedBill(targetApartment.getId(), newYm.atDay(1), "modify reading");

        if (indexLogRepository.existsByApartmentIdAndDataTransmisieiBetweenAndIdNot(
                targetApartment.getId(), newYm.atDay(1), newYm.atEndOfMonth(), id)) {
            throw new ConflictException("An index reading already exists for this apartment in " + newYm);
        }

        Optional<IndexLog> prev = indexLogRepository
                .findTopByApartmentIdAndDataTransmisieiBeforeAndIdNotOrderByDataTransmisieiDescIdDesc(
                        targetApartment.getId(), date, id);
        validateMonotonic(request, prev.orElse(null));

        existing.setApartment(targetApartment);
        existing.setIndexApaRece(request.indexApaRece());
        existing.setIndexApaCalda(request.indexApaCalda());
        existing.setDataTransmisiei(date);
        return IndexLogResponse.from(indexLogRepository.save(existing));
    }

    @Transactional
    public void delete(AuthenticatedUser user, UUID id) {
        IndexLog existing = loadLog(id);
        apartmentService.assertApartmentAccess(user, existing.getApartment());
        LocalDate monthStart = YearMonth.from(existing.getDataTransmisiei()).atDay(1);
        ensureNoPublishedBill(existing.getApartment().getId(), monthStart, "delete reading");
        indexLogRepository.delete(existing);
        indexLogRepository.flush();
    }

    private IndexLog loadLog(UUID id) {
        return indexLogRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Index log not found: " + id));
    }

    private void ensureNoPublishedBill(UUID apartmentId, LocalDate monthStart, String action) {
        if (billRepository.existsByApartmentIdAndLunaFacturareAndStatusTrimisaTrue(apartmentId, monthStart)) {
            throw new ConflictException("Cannot " + action + " for a month whose bill is already published");
        }
    }

    private static void validateMonotonic(IndexLogRequest request, IndexLog previous) {
        if (previous == null) {
            return;
        }
        if (request.indexApaRece() < previous.getIndexApaRece()) {
            throw new BadRequestException(
                    "Cold water index cannot be lower than previous reading (" + previous.getIndexApaRece() + ")");
        }
        if (request.indexApaCalda() < previous.getIndexApaCalda()) {
            throw new BadRequestException(
                    "Hot water index cannot be lower than previous reading (" + previous.getIndexApaCalda() + ")");
        }
    }
}
