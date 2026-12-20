package com.bhuvan.energypulse.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.bhuvan.energypulse.model.MeterReading;

/**
 * Where meter readings are stored. Every method takes the home id, so one
 * home's readings can never be read through another home.
 */
public interface ReadingRepository {

    /** Stores the readings; returns how many replaced a reading already stored at the same time. */
    int saveAll(long homeId, List<MeterReading> readings);

    /** Readings with from <= timestamp < to, oldest first. */
    List<MeterReading> findBetween(long homeId, LocalDateTime from, LocalDateTime to);

    int count(long homeId);

    /** Optional, because a home with no readings has no first or last one. */
    Optional<MeterReading> findFirst(long homeId);

    Optional<MeterReading> findLast(long homeId);

    void deleteAllForHome(long homeId);
}
