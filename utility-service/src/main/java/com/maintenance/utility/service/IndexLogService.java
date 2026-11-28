package com.maintenance.utility.service;

import com.maintenance.utility.domain.ReadingHistory;
import com.maintenance.utility.dto.IndexLogDto;
import com.maintenance.utility.dto.IndexLogRequest;
import com.maintenance.utility.entity.ApartmentRef;
import com.maintenance.utility.entity.Bill;
import com.maintenance.utility.entity.IndexLog;
import com.maintenance.utility.exception.ConflictException;
import com.maintenance.utility.exception.ResourceNotFoundException;
import com.maintenance.utility.repository.BillRepository;
import com.maintenance.utility.repository.IndexLogFilter;
import com.maintenance.utility.repository.IndexLogRepository;
import com.maintenance.utility.security.AuthenticatedUser;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

@Service
public class IndexLogService {

    public static final Sort SORT = Sort.by(
            Sort.Order.desc("dataTransmisiei"),
            Sort.Order.asc("apartment.scara.denumire"),
            Sort.Order.asc("apartment.numarApartament")
    );

    private final IndexLogRepository logs;
    private final BillRepository bills;
    private final AccessGuard guard;

    public IndexLogService(IndexLogRepository logs, BillRepository bills, AccessGuard guard) {
        this.logs = logs;
        this.bills = bills;
        this.guard = guard;
    }

    @Transactional(readOnly = true)
    public List<IndexLogDto> list(AuthenticatedUser user, UUID apartmentId, String month) {
        if (apartmentId != null) {
            guard.loadApartment(user, apartmentId);
        }
        var filter = new IndexLogFilter(
                apartmentId,
                user.isAdmin() ? null : user.id(),
                guard.parseOptionalMonth(month)
        );
        return logs.findAll(filter.toSpecification(), SORT).stream().map(IndexLogDto::from).toList();
    }

    @Transactional
    public IndexLogDto create(AuthenticatedUser user, IndexLogRequest req) {
        ApartmentRef apt = guard.loadApartment(user, req.apartmentId());
        LocalDate date = req.dataTransmisiei() != null ? req.dataTransmisiei() : LocalDate.now();
        validateReading(apt.getId(), date, req, null);

        IndexLog saved = logs.save(new IndexLog(apt, req.indexApaRece(), req.indexApaCalda(), date));
        return IndexLogDto.from(saved);
    }

    @Transactional
    public IndexLogDto update(AuthenticatedUser user, UUID id, IndexLogRequest req) {
        IndexLog existing = loadLog(id);
        guard.assertOwns(user, existing.getApartment());
        ApartmentRef target = guard.loadApartment(user, req.apartmentId());

        LocalDate date = req.dataTransmisiei() != null ? req.dataTransmisiei() : LocalDate.now();
        ensureUnpublished(existing.getApartment().getId(), YearMonth.from(existing.getDataTransmisiei()), "modify");
        validateReading(target.getId(), date, req, id);

        existing.setApartment(target);
        existing.setIndexApaRece(req.indexApaRece());
        existing.setIndexApaCalda(req.indexApaCalda());
        existing.setDataTransmisiei(date);
        return IndexLogDto.from(logs.save(existing));
    }

    @Transactional
    public void delete(AuthenticatedUser user, UUID id) {
        IndexLog existing = loadLog(id);
        guard.assertOwns(user, existing.getApartment());
        ensureUnpublished(existing.getApartment().getId(), YearMonth.from(existing.getDataTransmisiei()), "delete");
        logs.delete(existing);
        logs.flush();
    }

    private IndexLog loadLog(UUID id) {
        return logs.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Index log not found: " + id));
    }

    private void validateReading(UUID apartmentId, LocalDate date, IndexLogRequest req, UUID ignoreId) {
        YearMonth ym = YearMonth.from(date);
        ensureUnpublished(apartmentId, ym, ignoreId == null ? "submit" : "modify");

        ReadingHistory history = new ReadingHistory(logs.findByApartmentId(apartmentId));
        if (history.hasReadingIn(ym, ignoreId)) {
            throw new ConflictException("An index reading already exists for this apartment in " + ym);
        }
        history.assertNotBelowPrevious(date, req.indexApaRece(), req.indexApaCalda(), ignoreId);
    }

    private void ensureUnpublished(UUID apartmentId, YearMonth ym, String action) {
        boolean published = bills.findForMonth(apartmentId, ym.atDay(1))
                .map(Bill::isPublished)
                .orElse(false);
        if (published) {
            throw new ConflictException("Cannot " + action + " reading for a month whose bill is already published");
        }
    }
}
