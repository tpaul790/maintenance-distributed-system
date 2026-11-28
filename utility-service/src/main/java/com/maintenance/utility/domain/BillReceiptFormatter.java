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
        YearMonth ym = YearMonth.from(bill.getLunaFacturare());

        String scaraSlug = apt.getScara().getDenumire().replaceAll("[^A-Za-z0-9_-]+", "-");
        String aptSlug = apt.getNumarApartament().replaceAll("[^A-Za-z0-9_-]+", "-");
        String filename = String.format("factura-%s-Ap%s-%s.txt", scaraSlug, aptSlug, ym);

        String tenantEmail = apt.getUser() != null ? apt.getUser().getEmail() : "Neasociat";
        String statusLabel = bill.isPublished() ? "PUBLICATA" : "CIORNA (NEPUBLICATA)";
        Optional<IndexLog> currentOpt = history.latestIn(ym);
        Optional<IndexLog> prevOpt = history.latestBefore(ym.atDay(1), currentOpt.map(IndexLog::getId).orElse(null));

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
}
