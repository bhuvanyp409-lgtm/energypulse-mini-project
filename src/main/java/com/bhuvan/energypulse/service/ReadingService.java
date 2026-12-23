package com.bhuvan.energypulse.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;

import com.bhuvan.energypulse.dto.ReadingRequest;
import com.bhuvan.energypulse.dto.ReadingResponse;
import com.bhuvan.energypulse.dto.ReadingSummary;
import com.bhuvan.energypulse.dto.ReadingsAddedResponse;
import com.bhuvan.energypulse.exception.HomeNotFoundException;
import com.bhuvan.energypulse.exception.InvalidDateRangeException;
import com.bhuvan.energypulse.model.MeterReading;
import com.bhuvan.energypulse.repository.HomeRepository;
import com.bhuvan.energypulse.repository.ReadingRepository;

/**
 * Rules for meter readings:
 *  - the home must exist (404 otherwise), checked before anything is stored;
 *  - a date range is whole days: from=2025-01-01&to=2025-01-01 means all of
 *    1 January, so "to" is turned into the start of the next day;
 *  - from after to is a client mistake (400); a range with no readings is
 *    fine and just gives an empty list.
 */
@Service
public class ReadingService {

    /** The web page shows at most this many rows, so a year of data doesn't make a huge page. */
    public static final int PAGE_ROWS = 200;

    private final HomeRepository homes;
    private final ReadingRepository readings;

    public ReadingService(HomeRepository homes, ReadingRepository readings) {
        this.homes = homes;
        this.readings = readings;
    }

    public ReadingsAddedResponse add(long homeId, List<ReadingRequest> requests) {
        return save(homeId, requests.stream().map(ReadingRequest::toReading).toList());
    }

    /** Shared by the JSON list and the CSV upload, so both count and replace the same way. */
    ReadingsAddedResponse save(long homeId, List<MeterReading> toSave) {
        requireHome(homeId);
        int replaced = readings.saveAll(homeId, toSave);
        return new ReadingsAddedResponse(homeId, toSave.size() - replaced, replaced, readings.count(homeId));
    }

    /** from and to may be null, meaning "from the first reading" and "to the last one". */
    public List<ReadingResponse> list(long homeId, LocalDate from, LocalDate to) {
        requireHome(homeId);
        return find(homeId, from, to).stream().map(ReadingResponse::from).toList();
    }

    public ReadingSummary summary(long homeId, LocalDate from, LocalDate to) {
        requireHome(homeId);
        List<MeterReading> matched = find(homeId, from, to);
        List<ReadingResponse> shown = matched.stream().limit(PAGE_ROWS).map(ReadingResponse::from).toList();
        return new ReadingSummary(shown, matched.size(), readings.count(homeId),
                readings.findFirst(homeId).map(MeterReading::timestamp).orElse(null),
                readings.findLast(homeId).map(MeterReading::timestamp).orElse(null));
    }

    private List<MeterReading> find(long homeId, LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidDateRangeException(from, to);
        }
        LocalDateTime start = from == null ? LocalDateTime.MIN : from.atStartOfDay();
        LocalDateTime end = to == null ? LocalDateTime.MAX : to.plusDays(1).atStartOfDay();
        return readings.findBetween(homeId, start, end);
    }

    void requireHome(long homeId) {
        if (homes.findById(homeId).isEmpty()) {
            throw new HomeNotFoundException(homeId);
        }
    }
}
