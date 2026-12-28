package com.bhuvan.energypulse.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Date;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import com.bhuvan.energypulse.dto.DemandLevels;
import com.bhuvan.energypulse.dto.HourlyAverage;
import com.bhuvan.energypulse.dto.OverviewResponse;
import com.bhuvan.energypulse.model.Home;
import com.bhuvan.energypulse.model.MeterReading;
import com.bhuvan.energypulse.repository.InMemoryHomeRepository;
import com.bhuvan.energypulse.repository.InMemoryReadingRepository;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;

/** Puts the same readings in PostgreSQL and in memory, then compares the SQL report with the overview. */
class EnergyReportSqlTest {

    // SQL and Java can round a value halfway between two thousandths differently.
    private static final double LAST_DIGIT = 0.00101;

    private static EmbeddedPostgres postgres;
    private static NamedParameterJdbcTemplate jdbc;
    private static String[] queries;

    private InMemoryReadingRepository readings;
    private InMemoryHomeRepository homes;
    private OverviewService service;

    @BeforeAll
    static void startPostgres() throws IOException {
        postgres = EmbeddedPostgres.start();
        new ResourceDatabasePopulator(new ClassPathResource("db/schema.sql"))
                .execute(postgres.getPostgresDatabase());
        jdbc = new NamedParameterJdbcTemplate(postgres.getPostgresDatabase());
        queries = new ClassPathResource("db/energy-report.sql")
                .getContentAsString(StandardCharsets.UTF_8).strip().split(";");
    }

    @AfterAll
    static void stopPostgres() throws IOException {
        if (postgres != null) {
            postgres.close();
        }
    }

    @BeforeEach
    void setUp() {
        jdbc.getJdbcTemplate().execute("TRUNCATE homes RESTART IDENTITY CASCADE");
        homes = new InMemoryHomeRepository();
        readings = new InMemoryReadingRepository();
        service = new OverviewService(homes, readings);
    }

    private long addHome(List<MeterReading> list) {
        long id = homes.save(new Home("Flat", null, Instant.EPOCH)).getId();
        Long sqlId = jdbc.getJdbcTemplate()
                .queryForObject("INSERT INTO homes (name) VALUES ('Flat') RETURNING id", Long.class);
        assertThat(sqlId).isEqualTo(id);

        readings.saveAll(id, list);
        jdbc.getJdbcTemplate().batchUpdate("INSERT INTO readings (home_id, ts, kw) VALUES (?, ?, ?)",
                list.stream().map(r -> new Object[] {id, r.timestamp(), r.kw()}).toList());
        return id;
    }

    private static List<MeterReading> randomReadings(long seed, LocalDateTime start, int count, int minutesApart) {
        Random random = new Random(seed);
        List<MeterReading> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            list.add(new MeterReading(start.plusMinutes((long) i * minutesApart), random.nextDouble() * 5));
        }
        return list;
    }

    private void assertReportMatchesOverview(long homeId) {
        OverviewResponse o = service.overview(homeId);
        Map<String, Object> summary = jdbc.queryForMap(queries[0], Map.of("home_id", homeId));

        assertThat(summary.get("readings")).isEqualTo((long) o.readings());
        assertThat(day(summary.get("first_day"))).isEqualTo(o.firstDay());
        assertThat(day(summary.get("last_day"))).isEqualTo(o.lastDay());
        assertThat(summary.get("busiest_hour")).isEqualTo(hour(o.busiestHour()));
        assertThat(summary.get("quietest_hour")).isEqualTo(hour(o.quietestHour()));
        assertSameKw(summary.get("average_kw"), o.averageKw());
        assertSameKw(summary.get("weekday_kw"), o.weekdayKw());
        assertSameKw(summary.get("weekend_kw"), o.weekendKw());
        DemandLevels levels = o.levels();
        assertSameKw(summary.get("low_below"), levels == null ? null : levels.lowBelow());
        assertSameKw(summary.get("high_from"), levels == null ? null : levels.highFrom());
        if (o.dailyKwh() == null) {
            assertThat(summary.get("daily_kwh")).isNull();
        } else {
            assertThat(((Number) summary.get("daily_kwh")).doubleValue()).isEqualTo(o.dailyKwh());
        }

        List<Map<String, Object>> hours = jdbc.queryForList(queries[1], Map.of("home_id", homeId));
        assertThat(hours).hasSize(24);
        for (int h = 0; h < 24; h++) {
            assertThat(hours.get(h).get("hour")).isEqualTo(h);
            assertSameKw(hours.get(h).get("kw"), o.hours().get(h).kw());
        }

        List<Map<String, Object>> months = jdbc.queryForList(queries[2], Map.of("home_id", homeId));
        assertThat(months).hasSameSizeAs(o.months());
        for (int m = 0; m < months.size(); m++) {
            assertThat(months.get(m).get("month")).isEqualTo(o.months().get(m).month());
            assertSameKw(months.get(m).get("kw"), o.months().get(m).kw());
        }
    }

    private static LocalDate day(Object date) {
        return date == null ? null : ((Date) date).toLocalDate();
    }

    private static Integer hour(HourlyAverage average) {
        return average == null ? null : average.hour();
    }

    private static void assertSameKw(Object sql, Double java) {
        if (java == null) {
            assertThat(sql).isNull();
        } else {
            assertThat(((Number) sql).doubleValue()).isCloseTo(java, within(LAST_DIGIT));
        }
    }

    @Test
    void matchesForTheSampleFile() throws IOException {
        try (InputStream file = Files.newInputStream(Path.of("samples/example_flat_15min.csv"))) {
            assertReportMatchesOverview(addHome(new CsvReadingParser().parse(file).readings()));
        }
    }

    @Test
    void matchesOverMoreThanAYear() {
        assertReportMatchesOverview(addHome(randomReadings(42, LocalDateTime.parse("2024-11-20T00:07"), 9000, 73)));
    }

    @Test
    void matchesWhenThereAreNoWeekendReadings() {
        assertReportMatchesOverview(addHome(List.of(
                new MeterReading(LocalDateTime.parse("2025-01-02T10:00"), 1.0),
                new MeterReading(LocalDateTime.parse("2025-01-03T23:45"), 2.0))));
    }

    @Test
    void aTieKeepsTheEarlierHour() {
        assertReportMatchesOverview(addHome(List.of(
                new MeterReading(LocalDateTime.parse("2025-01-04T09:00"), 2.0),
                new MeterReading(LocalDateTime.parse("2025-01-04T21:00"), 2.0))));
    }

    @Test
    void matchesForAHomeWithNoReadings() {
        assertReportMatchesOverview(addHome(List.of()));
    }

    @Test
    void leavesOutOtherHomes() {
        long flat = addHome(randomReadings(1, LocalDateTime.parse("2025-01-01T00:00"), 500, 60));
        long other = addHome(randomReadings(2, LocalDateTime.parse("2025-03-01T00:00"), 300, 60));

        assertReportMatchesOverview(flat);
        assertReportMatchesOverview(other);
    }
}
