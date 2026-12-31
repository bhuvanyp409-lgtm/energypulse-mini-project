package com.bhuvan.energypulse.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.ToDoubleFunction;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.bhuvan.energypulse.model.FeatureRow;
import com.bhuvan.energypulse.model.ForecastModel;
import com.bhuvan.energypulse.model.ModelScore;

class ModelTrainerTest {

    private static final Instant NOW = Instant.parse("2025-06-01T10:00:00Z");

    private final ModelTrainer trainer = new ModelTrainer(Clock.fixed(NOW, ZoneOffset.UTC));
    private final Random random = new Random(7);

    private List<FeatureRow> rows(int count, int months, ToDoubleFunction<FeatureRow> kw) {
        return IntStream.range(0, count).mapToObj(i -> {
            FeatureRow row = new FeatureRow(random.nextInt(24), 1 + random.nextInt(months), 1 + random.nextInt(7),
                    random.nextDouble() * 3, 0);
            return new FeatureRow(row.hour(), row.month(), row.weekday(), row.previousHourKw(), kw.applyAsDouble(row));
        }).toList();
    }

    @Test
    void findsAStraightLinePattern() {
        ModelScore score = trainer.linearRegression(
                rows(1000, 12, r -> 0.3 + 0.1 * r.hour() + 0.02 * r.month() + 0.5 * r.previousHourKw()));

        assertThat(score.model()).isEqualTo(ForecastModel.LINEAR_REGRESSION);
        assertThat(score.trainRows()).isEqualTo(800);
        assertThat(score.testRows()).isEqualTo(200);
        assertThat(score.r2()).isCloseTo(1, within(1e-9));
        assertThat(score.mae()).isCloseTo(0, within(1e-9));
        assertThat(score.rmse()).isCloseTo(0, within(1e-9));
        assertThat(score.trainedAt()).isEqualTo(NOW);
    }

    @Test
    void worksWhenTheMonthNeverChanges() {
        ModelScore score = trainer.linearRegression(rows(300, 1, r -> 1 + 0.1 * r.hour()));

        assertThat(score.r2()).isCloseTo(1, within(1e-9));
    }

    @Test
    void randomUseCannotBePredicted() {
        ModelScore score = trainer.linearRegression(rows(5000, 12, r -> random.nextDouble()));

        assertThat(score.r2()).isCloseTo(0, within(0.05));
        assertThat(score.mae()).isCloseTo(0.25, within(0.02));
        assertThat(score.rmse()).isCloseTo(Math.sqrt(1 / 12.0), within(0.02));
    }

    @Test
    void constantUseHasNoR2() {
        ModelScore score = trainer.linearRegression(rows(300, 12, r -> 2));

        assertThat(score.r2()).isNull();
        assertThat(score.mae()).isCloseTo(0, within(1e-9));
    }

    @Test
    void theSameRowsGiveTheSameScore() {
        List<FeatureRow> rows = rows(1000, 12, r -> random.nextDouble());

        assertThat(trainer.linearRegression(rows)).isEqualTo(trainer.linearRegression(rows));
    }

    @Test
    void usesASampleOfVeryLongHistories() {
        List<FeatureRow> rows = Collections.nCopies(ModelTrainer.MAX_ROWS + 1000, new FeatureRow(1, 1, 1, 1, 1));

        ModelScore score = trainer.linearRegression(rows);

        assertThat(score.trainRows() + score.testRows()).isEqualTo(ModelTrainer.MAX_ROWS);
    }
}
