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

/** Keeps readings in memory, sorted by time, so they are lost on restart. */
@Repository
public class InMemoryReadingRepository implements ReadingRepository {

    private final Map<Long, NavigableMap<LocalDateTime, Double>> byHome = new ConcurrentHashMap<>();

    @Override
    public int saveAll(long homeId, List<MeterReading> readings) {
        NavigableMap<LocalDateTime, Double> series =
                byHome.computeIfAbsent(homeId, id -> new ConcurrentSkipListMap<>());
        int replaced = 0;
        for (MeterReading reading : readings) {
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

    private NavigableMap<LocalDateTime, Double> series(long homeId) {
        return byHome.getOrDefault(homeId, new ConcurrentSkipListMap<>());
    }
}
