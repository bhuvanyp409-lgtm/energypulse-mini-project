package com.bhuvan.energypulse.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;

import org.springframework.stereotype.Repository;

import com.bhuvan.energypulse.model.MeterReading;

/**
 * Keeps readings in memory until we add PostgreSQL (Day 8).
 *
 * One map per home: home id -> (time -> kW). The inner map is a
 * ConcurrentSkipListMap, which is a sorted map that is safe for many threads:
 *  - sorted by time, so readings come back oldest first for free;
 *  - subMap(from, to) gives a date range without scanning every reading;
 *  - the time is the key, so the same time twice keeps one value (the newest).
 */
@Repository
public class InMemoryReadingRepository implements ReadingRepository {

    private final Map<Long, NavigableMap<LocalDateTime, Double>> byHome = new ConcurrentHashMap<>();

    @Override
    public int saveAll(long homeId, List<MeterReading> readings) {
        NavigableMap<LocalDateTime, Double> series =
                byHome.computeIfAbsent(homeId, id -> new ConcurrentSkipListMap<>());
        int replaced = 0;
        for (MeterReading reading : readings) {
            // put() returns the old value, or null if this time was new.
            if (series.put(reading.timestamp(), reading.kw()) != null) {
                replaced++;
            }
        }
        return replaced;
    }

    @Override
    public List<MeterReading> findBetween(long homeId, LocalDateTime from, LocalDateTime to) {
        return series(homeId).subMap(from, true, to, false).entrySet().stream()
                .map(e -> new MeterReading(e.getKey(), e.getValue()))
                .toList();
    }

    @Override
    public int count(long homeId) {
        return series(homeId).size();
    }

    @Override
    public Optional<MeterReading> findFirst(long homeId) {
        return Optional.ofNullable(series(homeId).firstEntry())
                .map(e -> new MeterReading(e.getKey(), e.getValue()));
    }

    @Override
    public Optional<MeterReading> findLast(long homeId) {
        return Optional.ofNullable(series(homeId).lastEntry())
                .map(e -> new MeterReading(e.getKey(), e.getValue()));
    }

    @Override
    public void deleteAllForHome(long homeId) {
        byHome.remove(homeId);
    }

    /** The home's readings, or an empty map if it has none yet (never null). */
    private NavigableMap<LocalDateTime, Double> series(long homeId) {
        return byHome.getOrDefault(homeId, new ConcurrentSkipListMap<>());
    }
}
