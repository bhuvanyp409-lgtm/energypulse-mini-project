package com.bhuvan.energypulse.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.bhuvan.energypulse.model.FeatureRow;
import com.bhuvan.energypulse.model.MeterReading;

class FeaturesTest {

    private static MeterReading at(String time, double kw) {
        return new MeterReading(LocalDateTime.parse(time), kw);
    }

    @Test
    void averagesTheHourBeforeWithoutTheReadingItself() {
        List<FeatureRow> rows = Features.from(List.of(
                at("2025-03-02T17:59", 100), at("2025-03-02T18:00", 1), at("2025-03-02T18:30", 2),
                at("2025-03-02T19:00", 9)));

        assertThat(rows).last().isEqualTo(new FeatureRow(19, 3, 7, 1.5, 9));
    }

    @Test
    void leavesOutTheFirstReadingAndTheFirstAfterAGap() {
        List<FeatureRow> rows = Features.from(List.of(
                at("2025-01-01T10:00", 1), at("2025-01-01T10:15", 2),
                at("2025-01-01T12:00", 3), at("2025-01-01T12:15", 4)));

        assertThat(rows).extracting(FeatureRow::kw).containsExactly(2.0, 4.0);
        assertThat(rows).extracting(FeatureRow::previousHourKw).containsExactly(1.0, 3.0);
    }

    @Test
    void hourlyReadingsUseTheReadingBefore() {
        assertThat(Features.from(List.of(at("2025-01-01T23:00", 1), at("2025-01-02T00:00", 2))))
                .containsExactly(new FeatureRow(0, 1, 4, 1, 2));
    }

    @Test
    void noReadingsGiveNoRows() {
        assertThat(Features.from(List.of())).isEmpty();
    }

    @Test
    void matchesASlowVersionOnUnevenReadings() {
        Random random = new Random(1);
        List<MeterReading> readings = new ArrayList<>();
        LocalDateTime time = LocalDateTime.parse("2025-01-01T00:00");
        for (int i = 0; i < 2000; i++) {
            time = time.plusMinutes(1 + random.nextInt(40));
            readings.add(new MeterReading(time, random.nextDouble() * 5));
        }

        List<Double> expected = new ArrayList<>();
        for (MeterReading reading : readings) {
            readings.stream()
                    .filter(r -> r.timestamp().isBefore(reading.timestamp())
                            && !r.timestamp().isBefore(reading.timestamp().minusHours(1)))
                    .mapToDouble(MeterReading::kw).average().ifPresent(expected::add);
        }

        List<FeatureRow> rows = Features.from(readings);
        assertThat(rows).hasSameSizeAs(expected);
        for (int i = 0; i < rows.size(); i++) {
            assertThat(rows.get(i).previousHourKw()).isCloseTo(expected.get(i), within(1e-9));
        }
    }
}
