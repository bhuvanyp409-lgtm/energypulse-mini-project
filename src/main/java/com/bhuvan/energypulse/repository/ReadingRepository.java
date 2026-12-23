package com.bhuvan.energypulse.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.bhuvan.energypulse.model.MeterReading;

public interface ReadingRepository {

    /** Returns how many readings replaced one already stored at the same time. */
    int saveAll(long homeId, List<MeterReading> readings);

    /** Readings with from <= timestamp < to, oldest first. */
    List<MeterReading> findBetween(long homeId, LocalDateTime from, LocalDateTime to);

    int count(long homeId);

    Optional<MeterReading> findFirst(long homeId);

    Optional<MeterReading> findLast(long homeId);

    void deleteAllForHome(long homeId);
}
