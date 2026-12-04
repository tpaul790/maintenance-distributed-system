package com.maintenance.utility.domain;

import com.maintenance.utility.entity.ApartmentRef;
import com.maintenance.utility.entity.Bill;
import com.maintenance.utility.entity.IndexLog;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.util.Locale;
import java.util.Optional;

@Component
public class BillReceiptFormatter {

    public record DownloadableBill(String filename, String content) {
    }

    public DownloadableBill format(Bill bill, ReadingHistory history) {
        ApartmentRef apt = bill.getApartment();
        YearMonth ym = YearMonth.from(bill.getBillingMonth());

        String entranceSlug = apt.getEntrance().getName().replaceAll("[^A-Za-z0-9_-]+", "-");
        String aptSlug = apt.getApartmentNumber().replaceAll("[^A-Za-z0-9_-]+", "-");
        String filename = String.format("bill-%s-Apt%s-%s.txt", entranceSlug, aptSlug, ym);

        String tenantEmail = apt.getUser() != null ? apt.getUser().getEmail() : "Unassigned";
        String statusLabel = bill.isPublished() ? "PUBLISHED" : "DRAFT (UNPUBLISHED)";
        Optional<IndexLog> currentOpt = history.latestIn(ym);
        Optional<IndexLog> prevOpt = history.latestBefore(ym.atDay(1), currentOpt.map(IndexLog::getId).orElse(null));

        StringBuilder sb = new StringBuilder();
        sb.append("============================================================\n");
        sb.append("                 MAINTENANCE BILL\n");
        sb.append("============================================================\n");
        sb.append(String.format(Locale.US, "Bill ID          : %s%n", bill.getId()));
        sb.append(String.format(Locale.US, "Billing month    : %s (%s)%n", ym, bill.getBillingMonth()));
        sb.append(String.format(Locale.US, "Status           : %s%n", statusLabel));
        sb.append("------------------------------------------------------------\n");
        sb.append(String.format(Locale.US, "Entrance         : %s%n", apt.getEntrance().getName()));
        sb.append(String.format(Locale.US, "Apartment        : %s%n", apt.getApartmentNumber()));
        sb.append(String.format(Locale.US, "Tenant           : %s%n", tenantEmail));
        sb.append(String.format(Locale.US, "Usable area      : %.2f sqm%n", apt.getUsableArea()));
        sb.append(String.format(Locale.US, "Persons          : %d%n", apt.getPersonsCount()));
        sb.append("------------------------------------------------------------\n");
        if (currentOpt.isPresent()) {
            IndexLog curr = currentOpt.get();
            sb.append(String.format(Locale.US, "Current index (%s): Cold water %.2f | Hot water %.2f%n",
                    curr.getSubmittedOn(), curr.getColdWaterIndex(), curr.getHotWaterIndex()));
            prevOpt.ifPresent(prev -> sb.append(String.format(
                    Locale.US, "Previous index (%s): Cold water %.2f | Hot water %.2f%n",
                    prev.getSubmittedOn(), prev.getColdWaterIndex(), prev.getHotWaterIndex())));
        } else {
            sb.append("Submitted index  : No reading recorded for this month\n");
        }
        sb.append("------------------------------------------------------------\n");
        sb.append(String.format(Locale.US, "TOTAL DUE        : %.2f RON%n", bill.getTotalAmount()));
        sb.append("============================================================\n");

        return new DownloadableBill(filename, sb.toString());
    }
}
