package com.bhuvan.energypulse.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;

import com.bhuvan.energypulse.config.TestDatabase;
import com.bhuvan.energypulse.model.FeatureRow;
import com.bhuvan.energypulse.model.Forecaster;
import com.bhuvan.energypulse.model.Home;
import com.bhuvan.energypulse.service.HomeService;
import com.bhuvan.energypulse.service.ModelTrainer;

@SpringBootTest
@Import(TestDatabase.class)
@DirtiesContext
class ForecasterRepositoryTest {

    private static final LocalDate DATE = LocalDate.parse("2026-03-07");

    @Autowired
    private ForecasterRepository forecasters;
    @Autowired
    private HomeRepository homes;
    @Autowired
    private HomeService homeService;
    @Autowired
    private JdbcTemplate jdbc;

    private long flat;
    private long parents;

    @BeforeEach
    void twoHomes() {
        flat = homes.save(new Home("Flat", null, Instant.EPOCH)).getId();
        parents = homes.save(new Home("Parents", null, Instant.EPOCH)).getId();
    }

    private static Forecaster usingEachHour(double kw) {
        List<FeatureRow> rows = IntStream.range(0, 1000)
                .mapToObj(i -> new FeatureRow(i % 24, 1 + i % 12, 1 + i % 7, 0, i % 24 * kw)).toList();
        return new ModelTrainer(Clock.systemUTC()).train(rows).forecaster();
    }

    private double forecast(long home) {
        return forecasters.findByHome(home).orElseThrow().predictKw(DATE, 19);
    }

    @Test
    void aSavedModelGivesTheSameForecasts() {
        Forecaster forecaster = usingEachHour(0.1);

        forecasters.save(flat, forecaster);

        assertThat(forecast(flat)).isEqualTo(forecaster.predictKw(DATE, 19));
        assertThat(forecasters.findByHome(parents)).isEmpty();
    }

    @Test
    void trainingAgainReplacesTheModel() {
        forecasters.save(flat, usingEachHour(0.1));
        Forecaster newer = usingEachHour(0.2);
        forecasters.save(flat, newer);

        assertThat(forecast(flat)).isEqualTo(newer.predictKw(DATE, 19));
    }

    @Test
    void deletingAHomeDeletesItsModel() {
        forecasters.save(flat, usingEachHour(0.1));

        homeService.delete(flat);

        assertThat(forecasters.findByHome(flat)).isEmpty();
    }

    @Test
    void aModelThatCannotBeReadCountsAsMissing() {
        jdbc.update("INSERT INTO forecasters (home_id, model) VALUES (?, ?)", flat, new byte[] {1, 2, 3});

        assertThat(forecasters.findByHome(flat)).isEmpty();
    }
}
