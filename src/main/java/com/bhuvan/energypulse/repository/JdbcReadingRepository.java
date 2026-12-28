package com.bhuvan.energypulse.repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import com.bhuvan.energypulse.model.MeterReading;

/**
 * Keeps readings in PostgreSQL. Not a Spring bean, because each reading needs its home in the
 * homes table and the app keeps homes in memory.
 */
public class JdbcReadingRepository implements ReadingRepository {

    private static final int BATCH_SIZE = 1000;

    private static final RowMapper<MeterReading> TO_READING =
            (row, n) -> new MeterReading(row.getObject("ts", LocalDateTime.class), row.getDouble("kw"));

    private final JdbcTemplate jdbc;

    public JdbcReadingRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public int saveAll(long homeId, List<MeterReading> readings) {
        // Saving in time order stops two uploads for one home from deadlocking.
        TreeMap<LocalDateTime, MeterReading> latest = new TreeMap<>();
        readings.forEach(reading -> latest.put(reading.timestamp(), reading));
        List<MeterReading> rows = List.copyOf(latest.values());

        List<MeterReading> existing = insertNew(homeId, rows);
        jdbc.batchUpdate("UPDATE readings SET kw = ? WHERE home_id = ? AND ts = ?", existing, BATCH_SIZE,
                (statement, reading) -> {
                    statement.setDouble(1, reading.kw());
                    statement.setLong(2, homeId);
                    statement.setObject(3, reading.timestamp());
                });
        return readings.size() - rows.size() + existing.size();
    }

    /** Returns the readings that were not inserted because their time is already stored. */
    private List<MeterReading> insertNew(long homeId, List<MeterReading> rows) {
        // Needs a count for every row, which the driver's reWriteBatchedInserts option takes away.
        int[][] batches = jdbc.batchUpdate(
                "INSERT INTO readings (home_id, ts, kw) VALUES (?, ?, ?) ON CONFLICT (home_id, ts) DO NOTHING",
                rows, BATCH_SIZE,
                (statement, reading) -> {
                    statement.setLong(1, homeId);
                    statement.setObject(2, reading.timestamp());
                    statement.setDouble(3, reading.kw());
                });
        List<MeterReading> existing = new ArrayList<>();
        int row = 0;
        for (int[] batch : batches) {
            for (int inserted : batch) {
                if (inserted == 0) {
                    existing.add(rows.get(row));
                }
                row++;
            }
        }
        return existing;
    }

    @Override
    public List<MeterReading> findBetween(long homeId, LocalDateTime from, LocalDateTime to) {
        return jdbc.query("SELECT ts, kw FROM readings WHERE home_id = ? AND ts >= ? AND ts < ? ORDER BY ts",
                TO_READING, homeId, from, to);
    }

    @Override
    public int count(long homeId) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM readings WHERE home_id = ?", Integer.class, homeId);
    }

    @Override
    public Optional<MeterReading> findFirst(long homeId) {
        return jdbc.query("SELECT ts, kw FROM readings WHERE home_id = ? ORDER BY ts LIMIT 1", TO_READING, homeId)
                .stream().findFirst();
    }

    @Override
    public Optional<MeterReading> findLast(long homeId) {
        return jdbc.query("SELECT ts, kw FROM readings WHERE home_id = ? ORDER BY ts DESC LIMIT 1", TO_READING, homeId)
                .stream().findFirst();
    }

    @Override
    public void deleteAllForHome(long homeId) {
        jdbc.update("DELETE FROM readings WHERE home_id = ?", homeId);
    }
}
