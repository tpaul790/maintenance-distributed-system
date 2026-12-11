package com.maintenance.utility.domain;

import com.maintenance.utility.entity.ApartmentRef;
import com.maintenance.utility.entity.IndexLog;
import com.maintenance.utility.entity.BuildingRef;
import com.maintenance.utility.entity.EntranceRef;
import com.maintenance.utility.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReadingHistoryTest {

    private final ApartmentRef apt = new ApartmentRef(
            UUID.randomUUID(), new EntranceRef(UUID.randomUUID(), "Entrance A", new BuildingRef(UUID.randomUUID(), UUID.randomUUID())), "1", 52.5, 2, null);

    @Test
    void computesFirstReadingAndDeltaUsage() {
        IndexLog oct = log(10.0, 5.0, LocalDate.of(2026, 10, 15));
        IndexLog nov = log(14.5, 7.0, LocalDate.of(2026, 11, 15));
        ReadingHistory history = new ReadingHistory(List.of(nov, oct));

        assertThat(history.waterUsageIn(YearMonth.of(2026, 10))).contains(new WaterUsage(10.0, 5.0));
        assertThat(history.waterUsageIn(YearMonth.of(2026, 11))).contains(new WaterUsage(4.5, 2.0));
        assertThat(history.waterUsageIn(YearMonth.of(2026, 12))).isEmpty();
    }

    @Test
    void detectsDuplicateInMonthRespectingIgnoreId() {
        IndexLog oct = log(10.0, 5.0, LocalDate.of(2026, 10, 15));
        ReadingHistory history = new ReadingHistory(List.of(oct));

        assertThat(history.hasReadingIn(YearMonth.of(2026, 10), null)).isTrue();
        assertThat(history.hasReadingIn(YearMonth.of(2026, 10), oct.getId())).isFalse();
        assertThat(history.hasReadingIn(YearMonth.of(2026, 11), null)).isFalse();
    }

    @Test
    void rejectsReadingLowerThanPrevious() {
        IndexLog oct = log(20.0, 10.0, LocalDate.of(2026, 10, 15));
        ReadingHistory history = new ReadingHistory(List.of(oct));

        assertThatThrownBy(() -> history.assertNotBelowPrevious(LocalDate.of(2026, 11, 15), 19.0, 10.0, null))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> history.assertNotBelowPrevious(LocalDate.of(2026, 11, 15), 20.0, 9.5, null))
                .isInstanceOf(BadRequestException.class);
    }

    private IndexLog log(double cold, double hot, LocalDate date) {
        IndexLog entry = new IndexLog(apt, cold, hot, date);
        ReflectionTestUtils.setField(entry, "id", UUID.randomUUID());
        return entry;
    }
}
