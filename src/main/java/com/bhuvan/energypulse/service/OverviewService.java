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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.bhuvan.energypulse.dto.DemandLevels;
import com.bhuvan.energypulse.dto.HourlyAverage;
import com.bhuvan.energypulse.dto.MonthlyAverage;
import com.bhuvan.energypulse.dto.OverviewResponse;
import com.bhuvan.energypulse.exception.HomeNotFoundException;
import com.bhuvan.energypulse.model.MeterReading;
import com.bhuvan.energypulse.repository.HomeRepository;
import com.bhuvan.energypulse.repository.ReadingRepository;

/** Values are rounded only in the response, so rounding can't change the busiest hour. */
@Service
public class OverviewService {

    private static final Logger log = LoggerFactory.getLogger(OverviewService.class);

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
        log.debug("Overview for home {} from {} readings", homeId, all.size());
        Map<Integer, Double> byHour = hourlyAverages(all);

        List<HourlyAverage> hours = IntStream.range(0, 24)
                .mapToObj(h -> new HourlyAverage(h, round(byHour.get(h))))
                .toList();

        // On a tie the earlier hour wins.
        Comparator<Map.Entry<Integer, Double>> byKw = Map.Entry.comparingByValue();
        HourlyAverage busiest = toHourly(byHour.entrySet().stream().max(byKw));
        HourlyAverage quietest = toHourly(byHour.entrySet().stream().min(byKw));

        Double average = all.isEmpty() ? null
                : all.stream().mapToDouble(MeterReading::kw).average().orElseThrow();
        Double dailyKwh = average == null ? null : Math.round(average * 24 * 10) / 10.0;

        List<MonthlyAverage> months = monthlyAverages(all).entrySet().stream()
                .map(e -> new MonthlyAverage(
                        e.getKey().getDisplayName(TextStyle.SHORT, Locale.ENGLISH), round(e.getValue())))
                .toList();

        Map<Boolean, Double> byWeekend = weekendAverages(all);

        return new OverviewResponse(homeId, all.size(),
                all.isEmpty() ? null : all.get(0).timestamp().toLocalDate(),
                all.isEmpty() ? null : all.get(all.size() - 1).timestamp().toLocalDate(),
                round(average), dailyKwh, busiest, quietest,
                round(byWeekend.get(false)), round(byWeekend.get(true)),
                demandLevels(all), hours, months);
    }

    static Map<Integer, Double> hourlyAverages(List<MeterReading> readings) {
        return readings.stream().collect(Collectors.groupingBy(
                r -> r.timestamp().getHour(),
                TreeMap::new,
                Collectors.averagingDouble(MeterReading::kw)));
    }

    static Map<Month, Double> monthlyAverages(List<MeterReading> readings) {
        return readings.stream().collect(Collectors.groupingBy(
                r -> r.timestamp().getMonth(),
                TreeMap::new,
                Collectors.averagingDouble(MeterReading::kw)));
    }

    /** Not partitioningBy: it would give 0.0 instead of nothing when there are no weekend readings. */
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
        double[] sorted = readings.stream().mapToDouble(MeterReading::kw).sorted().toArray();
        return new DemandLevels(round(percentile(sorted, 0.5)), round(percentile(sorted, 0.9)));
    }

    /** Interpolates between the two nearest values, like pandas does by default. */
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
