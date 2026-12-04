package com.maintenance.utility.domain;

import com.maintenance.utility.entity.IndexLog;
import com.maintenance.utility.exception.BadRequestException;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Queries over one apartment's meter readings in chronological order. */
public class ReadingHistory {

    private final List<IndexLog> logs;

    public ReadingHistory(List<IndexLog> logs) {
        this.logs = logs.stream()
                .sorted(Comparator.comparing(IndexLog::getSubmittedOn))
                .toList();
    }

    public boolean hasReadingIn(YearMonth month, UUID ignoreId) {
        return logs.stream()
                .filter(log -> notIgnored(log, ignoreId))
                .anyMatch(log -> YearMonth.from(log.getSubmittedOn()).equals(month));
    }

    public Optional<IndexLog> latestIn(YearMonth month) {
        return logs.stream()
                .filter(log -> YearMonth.from(log.getSubmittedOn()).equals(month))
                .reduce((first, second) -> second);
    }

    public Optional<IndexLog> latestBefore(LocalDate date, UUID ignoreId) {
        return logs.stream()
                .filter(log -> notIgnored(log, ignoreId))
                .filter(log -> log.getSubmittedOn().isBefore(date))
                .reduce((first, second) -> second);
    }

    public void assertNotBelowPrevious(LocalDate date, double cold, double hot, UUID ignoreId) {
        latestBefore(date, ignoreId).ifPresent(prev -> {
            if (cold < prev.getColdWaterIndex()) {
                throw new BadRequestException(
                        "Cold water index cannot be lower than previous reading (" + prev.getColdWaterIndex() + ")");
            }
            if (hot < prev.getHotWaterIndex()) {
                throw new BadRequestException(
                        "Hot water index cannot be lower than previous reading (" + prev.getHotWaterIndex() + ")");
            }
        });
    }

    public Optional<WaterUsage> waterUsageIn(YearMonth month) {
        Optional<IndexLog> currentOpt = latestIn(month);
        if (currentOpt.isEmpty()) {
            return Optional.empty();
        }
        IndexLog current = currentOpt.get();
        Optional<IndexLog> previous = latestBefore(month.atDay(1), current.getId());

        double cold = previous.map(p -> Math.max(0.0, current.getColdWaterIndex() - p.getColdWaterIndex()))
                .orElse(current.getColdWaterIndex());
        double hot = previous.map(p -> Math.max(0.0, current.getHotWaterIndex() - p.getHotWaterIndex()))
                .orElse(current.getHotWaterIndex());
        return Optional.of(new WaterUsage(cold, hot));
    }

    private static boolean notIgnored(IndexLog log, UUID ignoreId) {
        return ignoreId == null || !Objects.equals(log.getId(), ignoreId);
    }
}
