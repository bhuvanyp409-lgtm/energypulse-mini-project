package com.bhuvan.energypulse.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import com.bhuvan.energypulse.model.MeterReading;
import com.bhuvan.energypulse.model.Reading;
import com.bhuvan.energypulse.model.ReadingId;

public interface ReadingRepository extends Repository<Reading, ReadingId>, ReadingBatchRepository {

    /** Readings with from <= timestamp < to, oldest first. */
    @Query("""
            select new com.bhuvan.energypulse.model.MeterReading(r.id.timestamp, r.kw) from Reading r
            where r.id.homeId = :homeId and r.id.timestamp >= :from and r.id.timestamp < :to
            order by r.id.timestamp""")
    List<MeterReading> findBetween(long homeId, LocalDateTime from, LocalDateTime to);

    /** Same range as findBetween, one page at a time. */
    @Query("""
            select new com.bhuvan.energypulse.model.MeterReading(r.id.timestamp, r.kw) from Reading r
            where r.id.homeId = :homeId and r.id.timestamp >= :from and r.id.timestamp < :to""")
    Page<MeterReading> findPage(long homeId, LocalDateTime from, LocalDateTime to, Pageable pageable);

    @Query("select count(r) from Reading r where r.id.homeId = :homeId")
    int count(long homeId);

    @Query("""
            select new com.bhuvan.energypulse.model.MeterReading(r.id.timestamp, r.kw) from Reading r
            where r.id.homeId = :homeId order by r.id.timestamp limit 1""")
    Optional<MeterReading> findFirst(long homeId);

    @Query("""
            select new com.bhuvan.energypulse.model.MeterReading(r.id.timestamp, r.kw) from Reading r
            where r.id.homeId = :homeId order by r.id.timestamp desc limit 1""")
    Optional<MeterReading> findLast(long homeId);
}
