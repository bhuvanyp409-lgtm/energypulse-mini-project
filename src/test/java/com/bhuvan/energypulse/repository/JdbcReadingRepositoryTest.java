package com.bhuvan.energypulse.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertTimeout;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import com.bhuvan.energypulse.model.MeterReading;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;

class JdbcReadingRepositoryTest {

    private static final LocalDateTime START = LocalDateTime.parse("2025-01-01T00:00");

    private static EmbeddedPostgres postgres;
    private static JdbcTemplate jdbc;

    private JdbcReadingRepository repository;
    private long flat;
    private long parents;

    @BeforeAll
    static void startPostgres() throws IOException {
        postgres = EmbeddedPostgres.start();
        new ResourceDatabasePopulator(new ClassPathResource("db/schema.sql"))
                .execute(postgres.getPostgresDatabase());
        jdbc = new JdbcTemplate(postgres.getPostgresDatabase());
    }

    @AfterAll
    static void stopPostgres() throws IOException {
        if (postgres != null) {
            postgres.close();
        }
    }

    @BeforeEach
    void setUp() {
        repository = new JdbcReadingRepository(jdbc);
        flat = addHome("Flat");
        parents = addHome("Parents");
    }

    private static long addHome(String name) {
        return jdbc.queryForObject("INSERT INTO homes (name) VALUES (?) RETURNING id", Long.class, name);
    }

    private static MeterReading at(String time, double kw) {
        return new MeterReading(LocalDateTime.parse(time), kw);
    }

    private static List<MeterReading> everyMinute(int count, double kw) {
        List<MeterReading> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            list.add(new MeterReading(START.plusMinutes(i), kw));
        }
        return list;
    }

    private List<MeterReading> all(long homeId) {
        return repository.findBetween(homeId, LocalDateTime.MIN, LocalDateTime.MAX);
    }

    @Test
    void readingsComeBackOldestFirstForTheirOwnHome() {
        repository.saveAll(flat, List.of(at("2025-01-02T10:00", 2.0), at("2025-01-01T10:00", 1.0)));
        repository.saveAll(parents, List.of(at("2025-01-01T10:00", 9.0)));

        assertThat(all(flat)).containsExactly(at("2025-01-01T10:00", 1.0), at("2025-01-02T10:00", 2.0));
        assertThat(repository.count(flat)).isEqualTo(2);
        assertThat(repository.findFirst(flat)).contains(at("2025-01-01T10:00", 1.0));
        assertThat(repository.findLast(flat)).contains(at("2025-01-02T10:00", 2.0));
    }

    @Test
    void rangeIncludesItsStartButNotItsEnd() {
        repository.saveAll(flat, List.of(
                at("2024-12-31T23:59", 1.0), at("2025-01-01T00:00", 2.0),
                at("2025-01-01T23:59", 3.0), at("2025-01-02T00:00", 4.0)));

        assertThat(repository.findBetween(flat, START, START.plusDays(1)))
                .extracting(MeterReading::kw).containsExactly(2.0, 3.0);
    }

    @Test
    void sameTimeAgainReplacesTheOldValue() {
        repository.saveAll(flat, List.of(at("2025-01-01T10:00", 1.0)));

        int replaced = repository.saveAll(flat, List.of(at("2025-01-01T10:00", 3.0), at("2025-01-01T10:15", 4.0)));

        assertThat(replaced).isEqualTo(1);
        assertThat(all(flat)).extracting(MeterReading::kw).containsExactly(3.0, 4.0);
    }

    @Test
    void theLastOfTwoReadingsInOneListWins() {
        int replaced = repository.saveAll(flat, List.of(at("2025-01-01T10:00", 1.0), at("2025-01-01T10:00", 3.0)));

        assertThat(replaced).isEqualTo(1);
        assertThat(all(flat)).containsExactly(at("2025-01-01T10:00", 3.0));
    }

    @Test
    void countsReplacedReadingsAcrossBatches() {
        repository.saveAll(flat, everyMinute(1500, 1.0));

        assertThat(repository.saveAll(flat, everyMinute(2500, 2.0))).isEqualTo(1500);
        assertThat(all(flat)).hasSize(2500).allMatch(reading -> reading.kw() == 2.0);
    }

    @Test
    void aHomeWithoutReadingsIsEmpty() {
        assertThat(repository.saveAll(flat, List.of())).isZero();
        assertThat(all(flat)).isEmpty();
        assertThat(repository.count(flat)).isZero();
        assertThat(repository.findFirst(flat)).isEmpty();
        assertThat(repository.findLast(flat)).isEmpty();
    }

    @Test
    void deletesOnlyOneHomesReadings() {
        repository.saveAll(flat, everyMinute(3, 1.0));
        repository.saveAll(parents, everyMinute(3, 1.0));

        repository.deleteAllForHome(flat);

        assertThat(repository.count(flat)).isZero();
        assertThat(repository.count(parents)).isEqualTo(3);
    }

    @Test
    void readingsNeedAHome() {
        assertThatThrownBy(() -> repository.saveAll(-1, everyMinute(1, 1.0)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void twoUploadsOfTheSameTimesBothFinish() {
        List<MeterReading> forwards = everyMinute(5000, 1.0);
        List<MeterReading> backwards = everyMinute(5000, 2.0);
        Collections.reverse(backwards);

        CompletableFuture<Integer> first = CompletableFuture.supplyAsync(() -> repository.saveAll(flat, forwards));
        CompletableFuture<Integer> second = CompletableFuture.supplyAsync(() -> repository.saveAll(flat, backwards));

        assertThat(first.join() + second.join()).isEqualTo(5000);
        assertThat(repository.count(flat)).isEqualTo(5000);
    }

    @Test
    void loadsFiftyThousandReadingsInAFewSeconds() {
        List<MeterReading> readings = everyMinute(50_000, 0.5);

        assertTimeout(Duration.ofSeconds(10), () -> repository.saveAll(flat, readings));

        assertThat(repository.count(flat)).isEqualTo(50_000);
    }
}
