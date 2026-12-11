package com.maintenance.utility.service;

import com.maintenance.utility.domain.BillCalculator;
import com.maintenance.utility.domain.BillReceiptFormatter;
import com.maintenance.utility.domain.BillReceiptFormatter.DownloadableBill;
import com.maintenance.utility.domain.ReadingHistory;
import com.maintenance.utility.domain.Tariffs;
import com.maintenance.utility.domain.WaterUsage;
import com.maintenance.utility.dto.BillDto;
import com.maintenance.utility.dto.CalculateBillsRequest;
import com.maintenance.utility.dto.CalculateBillsResponse;
import com.maintenance.utility.dto.PublishBillsRequest;
import com.maintenance.utility.dto.PublishBillsResponse;
import com.maintenance.utility.entity.ApartmentRef;
import com.maintenance.utility.entity.Bill;
import com.maintenance.utility.exception.ConflictException;
import com.maintenance.utility.exception.ResourceNotFoundException;
import com.maintenance.utility.repository.BillFilter;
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
import java.util.Optional;
import java.util.UUID;

@Service
public class BillService {

    public static final Sort SORT = Sort.by(
            Sort.Order.desc("billingMonth"),
            Sort.Order.asc("apartment.entrance.name"),
            Sort.Order.asc("apartment.apartmentNumber")
    );

    private final BillRepository bills;
    private final IndexLogRepository logs;
    private final AccessGuard guard;
    private final BillCalculator calculator;
    private final BillReceiptFormatter formatter;

    public BillService(
            BillRepository bills,
            IndexLogRepository logs,
            AccessGuard guard,
            BillCalculator calculator,
            BillReceiptFormatter formatter
    ) {
        this.bills = bills;
        this.logs = logs;
        this.guard = guard;
        this.calculator = calculator;
        this.formatter = formatter;
    }

    @Transactional(readOnly = true)
    public List<BillDto> list(AuthenticatedUser user, UUID apartmentId, String month, Boolean published) {
        if (apartmentId != null) {
            guard.loadApartment(user, apartmentId);
        }
        var filter = new BillFilter(
                apartmentId,
                user.isAdmin() ? null : user.id(),
                user.isAdmin() ? user.id() : null,
                guard.parseOptionalMonth(month),
                user.isAdmin() ? published : Boolean.TRUE
        );
        return bills.findAll(filter.toSpecification(), SORT).stream().map(BillDto::from).toList();
    }

    @Transactional(readOnly = true)
    public BillDto get(AuthenticatedUser user, UUID id) {
        return BillDto.from(loadVisibleBill(user, id));
    }

    @Transactional
    public CalculateBillsResponse calculate(AuthenticatedUser user, CalculateBillsRequest req) {
        guard.requireAdmin(user);
        YearMonth ym = guard.parseMonth(req.month());
        LocalDate monthStart = ym.atDay(1);
        Tariffs rates = Tariffs.from(req);
        boolean recalculate = req.recalculateDrafts() == null || req.recalculateDrafts();

        int created = 0;
        int updated = 0;
        int skipped = 0;
        int missingReadings = 0;
        List<BillDto> results = new ArrayList<>();

        for (ApartmentRef apt : guard.visibleApartments(user)) {
            ReadingHistory history = new ReadingHistory(logs.findByApartmentId(apt.getId()));
            Optional<WaterUsage> usage = history.waterUsageIn(ym);
            if (usage.isEmpty()) {
                missingReadings++;
            }

            double total = calculator.compute(apt, usage.orElse(WaterUsage.ZERO), rates);
            Optional<Bill> existingOpt = bills.findForMonth(apt.getId(), monthStart);

            if (existingOpt.isEmpty()) {
                results.add(BillDto.from(bills.save(new Bill(apt, total, monthStart, false))));
                created++;
                continue;
            }
            Bill existing = existingOpt.get();
            if (existing.isPublished()) {
                results.add(BillDto.from(existing));
                skipped++;
            } else if (recalculate) {
                existing.setTotalAmount(total);
                results.add(BillDto.from(bills.save(existing)));
                updated++;
            } else {
                results.add(BillDto.from(existing));
            }
        }
        return new CalculateBillsResponse(ym.toString(), created, updated, skipped, missingReadings, results);
    }

    @Transactional
    public PublishBillsResponse publishMonth(AuthenticatedUser user, PublishBillsRequest req) {
        guard.requireAdmin(user);
        YearMonth ym = guard.parseMonth(req.month());
        List<Bill> drafts = bills.findDrafts(ym.atDay(1), user.id());
        drafts.forEach(Bill::publish);
        List<BillDto> published = bills.saveAll(drafts).stream().map(BillDto::from).toList();
        return new PublishBillsResponse(ym.toString(), published.size(), published);
    }

    @Transactional
    public BillDto publishOne(AuthenticatedUser user, UUID id) {
        guard.requireAdmin(user);
        Bill bill = loadManagedBill(user, id);
        bill.publish();
        return BillDto.from(bills.save(bill));
    }

    @Transactional
    public void delete(AuthenticatedUser user, UUID id) {
        guard.requireAdmin(user);
        Bill bill = loadManagedBill(user, id);
        if (bill.isPublished()) {
            throw new ConflictException("Cannot delete a published bill");
        }
        bills.delete(bill);
        bills.flush();
    }

    @Transactional(readOnly = true)
    public DownloadableBill download(AuthenticatedUser user, UUID id) {
        Bill bill = loadVisibleBill(user, id);
        ReadingHistory history = new ReadingHistory(logs.findByApartmentId(bill.getApartment().getId()));
        return formatter.format(bill, history);
    }

    private Bill loadBill(UUID id) {
        return bills.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found: " + id));
    }

    private Bill loadManagedBill(AuthenticatedUser user, UUID id) {
        Bill bill = loadBill(id);
        if (!guard.canAccess(user, bill.getApartment())) {
            throw new ResourceNotFoundException("Bill not found: " + id);
        }
        return bill;
    }

    private Bill loadVisibleBill(AuthenticatedUser user, UUID id) {
        Bill bill = loadManagedBill(user, id);
        if (!user.isAdmin() && !bill.isPublished()) {
            throw new ResourceNotFoundException("Bill not found: " + id);
        }
        return bill;
    }
}
