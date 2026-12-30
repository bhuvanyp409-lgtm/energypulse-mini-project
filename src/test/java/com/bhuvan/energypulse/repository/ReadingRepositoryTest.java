package com.bhuvan.energypulse.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertTimeout;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TimeZone;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import com.bhuvan.energypulse.config.TestDatabase;
import com.bhuvan.energypulse.model.Home;
import com.bhuvan.energypulse.model.MeterReading;
import com.bhuvan.energypulse.model.Reading;

@SpringBootTest
@Import(TestDatabase.class)
class ReadingRepositoryTest {

    private static final LocalDateTime START = LocalDateTime.parse("2025-01-01T00:00");

    @Autowired
    private ReadingRepository repository;
    @Autowired
    private HomeRepository homes;
    @Autowired
    private TransactionTemplate transaction;
    @Autowired
    private JdbcTemplate jdbc;

    private long flat;
    private long parents;

    @BeforeEach
    void setUp() {
        flat = addHome("Flat");
        parents = addHome("Parents");
    }

    private long addHome(String name) {
        return homes.save(new Home(name, null, Instant.EPOCH)).getId();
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
    void aPageIsSortedAndCountsOnlyTheRange() {
        repository.saveAll(flat, List.of(
                at("2025-01-01T10:00", 1.0), at("2025-01-01T11:00", 3.0),
                at("2025-01-01T12:00", 2.0), at("2025-01-02T10:00", 9.0)));
        repository.saveAll(parents, List.of(at("2025-01-01T10:00", 8.0)));

        Page<MeterReading> page = repository.findPage(flat, START, START.plusDays(1),
                PageRequest.of(0, 2, Sort.by("kw").descending().and(Sort.by("id.timestamp"))));

        assertThat(page).containsExactly(at("2025-01-01T11:00", 3.0), at("2025-01-01T12:00", 2.0));
        assertThat(page.getTotalElements()).isEqualTo(3);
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
    void deletingAHomeDeletesOnlyItsReadings() {
        repository.saveAll(flat, everyMinute(3, 1.0));
        repository.saveAll(parents, everyMinute(3, 1.0));

        transaction.execute(status -> homes.removeById(flat));

        assertThat(repository.count(flat)).isZero();
        assertThat(repository.count(parents)).isEqualTo(3);
    }

    @Test
    void aHomeListsItsReadingsInOrder() {
        repository.saveAll(flat, List.of(at("2025-01-02T10:00", 2.0), at("2025-01-01T10:00", 1.0)));
        repository.saveAll(parents, everyMinute(3, 9.0));

        List<Double> kw = transaction.execute(status -> homes.findById(flat).orElseThrow()
                .getReadings().stream().map(Reading::getKw).toList());

        assertThat(kw).containsExactly(1.0, 2.0);
    }

    @Test
    void keepsTimesThatAClockChangeSkips() {
        TimeZone before = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"));
        try {
            MeterReading skipped = at("2025-03-09T02:30", 1.0);
            repository.saveAll(flat, List.of(skipped));

            assertThat(repository.findBetween(flat, skipped.timestamp(), skipped.timestamp().plusMinutes(1)))
                    .containsExactly(skipped);
        } finally {
            TimeZone.setDefault(before);
        }
    }

    @Test
    void readingsNeedAHome() {
        assertThatThrownBy(() -> repository.saveAll(-1, everyMinute(1, 1.0)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void aBadRowRollsBackTheEarlierBatches() {
        repository.saveAll(flat, everyMinute(1, 1.0));
        List<MeterReading> readings = everyMinute(2500, 2.0);
        readings.set(2400, new MeterReading(START.plusMinutes(2400), -1));

        assertThatThrownBy(() -> repository.saveAll(flat, readings))
                .isInstanceOf(DataIntegrityViolationException.class);

        assertThat(all(flat)).containsExactly(new MeterReading(START, 1.0));
    }

    @Test
    void deletingAHomeWaitsForItsUpload() {
        repository.saveAll(flat, everyMinute(2, 1.0));

        CompletableFuture<Integer> deleted = transaction.execute(status -> {
            repository.saveAll(flat, List.of(new MeterReading(START.plusMinutes(1), 2.0)));
            CompletableFuture<Integer> delete = CompletableFuture.supplyAsync(
                    () -> transaction.execute(other -> homes.removeById(flat)));
            assertThatThrownBy(() -> delete.get(300, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
            repository.saveAll(flat, List.of(new MeterReading(START, 2.0)));
            return delete;
        });

        assertThat(deleted.join()).isEqualTo(1);
        assertThat(repository.count(flat)).isZero();
    }

    @Test
    void aDateRangeUsesTheIndex() {
        repository.saveAll(flat, everyMinute(20_000, 0.5));
        repository.saveAll(parents, everyMinute(20_000, 0.5));
        jdbc.execute("ANALYZE readings");

        List<String> plan = jdbc.queryForList("""
                EXPLAIN ANALYZE SELECT ts, kw FROM readings
                WHERE home_id = ? AND ts >= ? AND ts < ? ORDER BY ts""",
                String.class, flat, START, START.plusDays(1));

        assertThat(String.join("\n", plan)).contains("readings_pkey").doesNotContain("Seq Scan");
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
