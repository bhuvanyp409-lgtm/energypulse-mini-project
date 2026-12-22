package com.bhuvan.energypulse.service;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.springframework.stereotype.Service;

import com.bhuvan.energypulse.dto.DemandLevels;
import com.bhuvan.energypulse.dto.HourlyAverage;
import com.bhuvan.energypulse.dto.MonthlyAverage;
import com.bhuvan.energypulse.dto.OverviewResponse;
import com.bhuvan.energypulse.exception.HomeNotFoundException;
import com.bhuvan.energypulse.model.MeterReading;
import com.bhuvan.energypulse.repository.HomeRepository;
import com.bhuvan.energypulse.repository.ReadingRepository;

/**
 * Works out a home's usage overview from its readings: the average kW for each
 * hour of the day and each month, the busiest and quietest hour, weekdays
 * against weekends, the energy used on an average day, and what counts as low
 * and high demand.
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
        // Energy (kWh) = power (kW) x time (h), so an average day is the average kW for 24 hours.
        Double dailyKwh = average == null ? null : Math.round(average * 24 * 10) / 10.0;

        List<MonthlyAverage> months = monthlyAverages(all).entrySet().stream()
                .map(e -> new MonthlyAverage(
                        e.getKey().getDisplayName(TextStyle.SHORT, Locale.ENGLISH), round(e.getValue())))
                .toList();

        // get() gives null when there were no readings on that kind of day.
        Map<Boolean, Double> byWeekend = weekendAverages(all);

        return new OverviewResponse(homeId, all.size(),
                all.isEmpty() ? null : all.get(0).timestamp().toLocalDate(),
                all.isEmpty() ? null : all.get(all.size() - 1).timestamp().toLocalDate(),
                round(average), dailyKwh, busiest, quietest,
                round(byWeekend.get(false)), round(byWeekend.get(true)),
                demandLevels(all), hours, months);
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

    /** Average kW for each month that has readings. Month is an enum, so TreeMap sorts January first. */
    static Map<Month, Double> monthlyAverages(List<MeterReading> readings) {
        return readings.stream().collect(Collectors.groupingBy(
                r -> r.timestamp().getMonth(),
                TreeMap::new,
                Collectors.averagingDouble(MeterReading::kw)));
    }

    /**
     * Average kW on weekends (key true) and weekdays (key false).
     *
     * groupingBy and not partitioningBy: partitioningBy always makes both
     * buckets, and averagingDouble gives 0.0 for an empty one, which would
     * wrongly say "used no power at weekends". With groupingBy a kind of day
     * that has no readings is missing from the map.
     */
    static Map<Boolean, Double> weekendAverages(List<MeterReading> readings) {
        return readings.stream().collect(Collectors.groupingBy(
                OverviewService::isWeekend,
                Collectors.averagingDouble(MeterReading::kw)));
    }

    private static boolean isWeekend(MeterReading reading) {
        DayOfWeek day = reading.timestamp().getDayOfWeek();
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    }

    private static DemandLevels demandLevels(List<MeterReading> readings) {
        if (readings.isEmpty()) {
            return null;
        }
        // Sorted once and used for both percentiles.
        double[] sorted = readings.stream().mapToDouble(MeterReading::kw).sorted().toArray();
        return new DemandLevels(round(percentile(sorted, 0.5)), round(percentile(sorted, 0.9)));
    }

    /**
     * The value that the given fraction of the sorted numbers fall below:
     * 0.5 is the median, 0.9 the 90th percentile.
     *
     * The position often lands between two values (the median of 4 numbers is
     * at 1.5), so it takes the matching point on the line between them. This is
     * the method pandas uses, so the answers match the Python version.
     */
    static double percentile(double[] sorted, double fraction) {
        double position = fraction * (sorted.length - 1);
        int below = (int) Math.floor(position);
        int above = (int) Math.ceil(position);
        return sorted[below] + (sorted[above] - sorted[below]) * (position - below);
    }

    private static HourlyAverage toHourly(Optional<Map.Entry<Integer, Double>> entry) {
        return entry.map(e -> new HourlyAverage(e.getKey(), round(e.getValue()))).orElse(null);
    }

    private static Double round(Double kw) {
        return kw == null ? null : Math.round(kw * 1000) / 1000.0;
    }
}
