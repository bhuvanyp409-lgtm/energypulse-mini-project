package com.bhuvan.energypulse.service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.springframework.stereotype.Service;

import com.bhuvan.energypulse.dto.HourlyAverage;
import com.bhuvan.energypulse.dto.OverviewResponse;
import com.bhuvan.energypulse.exception.HomeNotFoundException;
import com.bhuvan.energypulse.model.MeterReading;
import com.bhuvan.energypulse.repository.HomeRepository;
import com.bhuvan.energypulse.repository.ReadingRepository;

/**
 * Works out a home's usage overview from its readings: the average kW for each
 * hour of the day, and the busiest and quietest hour.
 *
 * The averages are calculated at full precision and only rounded (to 3 places,
 * like the Python version) when they are put into the response, so rounding
 * never changes which hour counts as the busiest.
 */
@Service
public class OverviewService {

    private final HomeRepository homes;
    private final ReadingRepository readings;

    public OverviewService(HomeRepository homes, ReadingRepository readings) {
        this.homes = homes;
        this.readings = readings;
    }

    public OverviewResponse overview(long homeId) {
        if (homes.findById(homeId).isEmpty()) {
            throw new HomeNotFoundException(homeId);
        }
        List<MeterReading> all = readings.findBetween(homeId, LocalDateTime.MIN, LocalDateTime.MAX);
        Map<Integer, Double> byHour = hourlyAverages(all);

        // All 24 hours, with null for an hour that has no readings.
        List<HourlyAverage> hours = IntStream.range(0, 24)
                .mapToObj(h -> new HourlyAverage(h, round(byHour.get(h))))
                .toList();

        // max/min keep the earlier hour when two hours tie.
        Comparator<Map.Entry<Integer, Double>> byKw = Map.Entry.comparingByValue();
        HourlyAverage busiest = toHourly(byHour.entrySet().stream().max(byKw));
        HourlyAverage quietest = toHourly(byHour.entrySet().stream().min(byKw));

        Double average = all.isEmpty() ? null
                : all.stream().mapToDouble(MeterReading::kw).average().orElseThrow();

        return new OverviewResponse(homeId, all.size(),
                all.isEmpty() ? null : all.get(0).timestamp().toLocalDate(),
                all.isEmpty() ? null : all.get(all.size() - 1).timestamp().toLocalDate(),
                round(average), busiest, quietest, hours);
    }

    /**
     * Average kW for each hour of the day that has readings.
     *
     * groupingBy puts every reading in a bucket by its hour; averagingDouble
     * then turns each bucket into its mean. TreeMap::new keeps the hours in
     * order 0..23. Hours with no readings are simply not in the map.
     */
    static Map<Integer, Double> hourlyAverages(List<MeterReading> readings) {
        return readings.stream().collect(Collectors.groupingBy(
                r -> r.timestamp().getHour(),
                TreeMap::new,
                Collectors.averagingDouble(MeterReading::kw)));
    }

    private static HourlyAverage toHourly(Optional<Map.Entry<Integer, Double>> entry) {
        return entry.map(e -> new HourlyAverage(e.getKey(), round(e.getValue()))).orElse(null);
    }

    private static Double round(Double kw) {
        return kw == null ? null : Math.round(kw * 1000) / 1000.0;
    }
}
