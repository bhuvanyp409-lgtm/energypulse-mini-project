package com.bhuvan.energypulse.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;

class SchemaTest {

    private static EmbeddedPostgres postgres;
    private static JdbcTemplate jdbc;

    private long flat;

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
    void addHome() {
        flat = jdbc.queryForObject("INSERT INTO homes (name) VALUES ('Flat') RETURNING id", Long.class);
    }

    private void addReading(long homeId, String kw) {
        jdbc.update("INSERT INTO readings (home_id, ts, kw) VALUES (?, '2025-01-01 00:15', ?::float8)", homeId, kw);
    }

    private int countReadings(long homeId) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM readings WHERE home_id = ?", Integer.class, homeId);
    }

    @Test
    void deletingAHomeDeletesOnlyItsReadings() {
        long other = jdbc.queryForObject("INSERT INTO homes (name) VALUES ('Other') RETURNING id", Long.class);
        addReading(flat, "0.5");
        addReading(other, "0.7");

        jdbc.update("DELETE FROM homes WHERE id = ?", flat);

        assertThat(countReadings(flat)).isZero();
        assertThat(countReadings(other)).isEqualTo(1);
    }

    @Test
    void aHomeHasOneReadingPerTime() {
        addReading(flat, "0.5");

        assertThatThrownBy(() -> addReading(flat, "0.6")).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void aReadingNeedsAHome() {
        assertThatThrownBy(() -> addReading(-1, "0.5")).isInstanceOf(DataIntegrityViolationException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.1", "NaN", "Infinity"})
    void refusesPowerThatIsNotARealAmount(String kw) {
        assertThatThrownBy(() -> addReading(flat, kw)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void zeroPowerIsAllowed() {
        addReading(flat, "0");

        assertThat(countReadings(flat)).isEqualTo(1);
    }
}
