package com.bhuvan.energypulse.repository;

import java.util.List;

import com.bhuvan.energypulse.model.MeterReading;

/** Saves with JDBC, because JPA would look up every reading before inserting it. */
public interface ReadingBatchRepository {

    /** Saves all or none. Returns how many readings replaced one already stored at the same time. */
    int saveAll(long homeId, List<MeterReading> readings);
}
