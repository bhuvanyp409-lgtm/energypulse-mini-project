package com.bhuvan.energypulse.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import com.bhuvan.energypulse.model.MeterReading;

/** Lets the service tests run without a database. Always sorts oldest first. */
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
    public Page<MeterReading> findPage(long homeId, LocalDateTime from, LocalDateTime to, Pageable pageable) {
        List<MeterReading> all = findBetween(homeId, from, to);
        if (pageable.isUnpaged()) {
            return new PageImpl<>(all);
        }
        List<MeterReading> page = all.stream().skip(pageable.getOffset()).limit(pageable.getPageSize()).toList();
        return new PageImpl<>(page, pageable, all.size());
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

    private NavigableMap<LocalDateTime, Double> series(long homeId) {
        return byHome.getOrDefault(homeId, new ConcurrentSkipListMap<>());
    }
}
