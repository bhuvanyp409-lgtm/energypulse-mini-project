package com.bhuvan.energypulse.repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import com.bhuvan.energypulse.model.MeterReading;

/** Spring Data adds this to ReadingRepository because its name ends in Impl. */
class ReadingBatchRepositoryImpl implements ReadingBatchRepository {

    private static final int BATCH_SIZE = 1000;

    private final JdbcTemplate jdbc;

    ReadingBatchRepositoryImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public int saveAll(long homeId, List<MeterReading> readings) {
        // Makes deleting the home wait for this upload. Otherwise the two can deadlock.
        jdbc.queryForList("SELECT id FROM homes WHERE id = ? FOR KEY SHARE", Long.class, homeId);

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
}
