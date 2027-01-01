package com.bhuvan.energypulse.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.ToDoubleFunction;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.bhuvan.energypulse.model.FeatureRow;
import com.bhuvan.energypulse.model.ForecastModel;
import com.bhuvan.energypulse.model.Forecaster;
import com.bhuvan.energypulse.model.MeterReading;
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

    private ModelScore linearRegression(List<FeatureRow> rows) {
        return trainer.train(rows).scores().get(0);
    }

    private ModelScore gradientBoosting(List<FeatureRow> rows) {
        return trainer.train(rows).scores().get(1);
    }

    @Test
    void findsAStraightLinePattern() {
        ModelScore score = linearRegression(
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
        ModelScore score = linearRegression(rows(300, 1, r -> 1 + 0.1 * r.hour()));

        assertThat(score.r2()).isCloseTo(1, within(1e-9));
    }

    @Test
    void randomUseCannotBePredicted() {
        ModelScore score = linearRegression(rows(5000, 12, r -> random.nextDouble()));

        assertThat(score.r2()).isCloseTo(0, within(0.05));
        assertThat(score.mae()).isCloseTo(0.25, within(0.02));
        assertThat(score.rmse()).isCloseTo(Math.sqrt(1 / 12.0), within(0.02));
    }

    @Test
    void constantUseHasNoR2() {
        ModelScore score = linearRegression(rows(300, 12, r -> 2));

        assertThat(score.r2()).isNull();
        assertThat(score.mae()).isCloseTo(0, within(1e-9));
    }

    @Test
    void theSameRowsGiveTheSameScore() {
        List<FeatureRow> rows = rows(1000, 12, r -> random.nextDouble());

        assertThat(linearRegression(rows)).isEqualTo(linearRegression(rows));
    }

    @Test
    void usesASampleOfVeryLongHistories() {
        List<FeatureRow> rows = Collections.nCopies(ModelTrainer.MAX_ROWS + 1000, new FeatureRow(1, 1, 1, 1, 1));

        ModelScore score = linearRegression(rows);

        assertThat(score.trainRows() + score.testRows()).isEqualTo(ModelTrainer.MAX_ROWS);
    }

    @Test
    void gradientBoostingBeatsTheBaselineWhenUseRisesAndFalls() {
        List<FeatureRow> rows = rows(2000, 12, r -> (r.hour() >= 18 && r.hour() < 22 ? 2 : 0.4)
                + 0.1 * random.nextDouble());

        ModelScore boosting = gradientBoosting(rows);

        assertThat(boosting.model()).isEqualTo(ForecastModel.GRADIENT_BOOSTING);
        assertThat(boosting.testRows()).isEqualTo(400);
        assertThat(boosting.r2()).isGreaterThan(0.95).isGreaterThan(linearRegression(rows).r2());
    }

    @Test
    void gradientBoostingBeatsTheBaselineOnTheSampleHome() throws Exception {
        List<MeterReading> readings;
        try (InputStream in = Files.newInputStream(Path.of("samples/example_flat_15min.csv"))) {
            readings = new CsvReadingParser().parse(in).readings();
        }
        List<FeatureRow> rows = Features.from(readings);

        ModelScore boosting = gradientBoosting(rows);
        ModelScore baseline = linearRegression(rows);

        assertThat(boosting.r2()).isGreaterThan(baseline.r2() + 0.1);
        assertThat(boosting.mae()).isLessThan(baseline.mae());
        assertThat(boosting.rmse()).isLessThan(baseline.rmse());
    }

    @Test
    void forecastsFollowTheHourAndWeekday() {
        Forecaster forecaster = trainer.train(rows(3000, 12,
                r -> r.weekday() >= 6 && r.hour() >= 12 ? 3 : 0.5)).forecaster();

        LocalDate saturday = LocalDate.parse("2026-03-07");
        assertThat(forecaster.predictKw(saturday, 15)).isCloseTo(3, within(0.1));
        assertThat(forecaster.predictKw(saturday, 5)).isCloseTo(0.5, within(0.1));
        assertThat(forecaster.predictKw(saturday.plusDays(2), 15)).isCloseTo(0.5, within(0.1));
    }

    @Test
    void forecastsAreNeverNegative() {
        Forecaster forecaster = trainer.train(rows(2000, 12, r -> r.hour() < 12 ? 0 : random.nextDouble() * 8))
                .forecaster();

        for (int hour = 0; hour < 24; hour++) {
            assertThat(forecaster.predictKw(LocalDate.parse("2026-03-07"), hour)).isNotNegative();
        }
    }
}
