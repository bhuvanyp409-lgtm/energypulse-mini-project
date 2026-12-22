package com.bhuvan.energypulse.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.bhuvan.energypulse.dto.DemandLevels;
import com.bhuvan.energypulse.dto.HomeRequest;
import com.bhuvan.energypulse.dto.HourlyAverage;
import com.bhuvan.energypulse.dto.MonthlyAverage;
import com.bhuvan.energypulse.dto.OverviewResponse;
import com.bhuvan.energypulse.dto.ReadingRequest;
import com.bhuvan.energypulse.exception.HomeNotFoundException;
import com.bhuvan.energypulse.model.MeterReading;
import com.bhuvan.energypulse.repository.InMemoryHomeRepository;
import com.bhuvan.energypulse.repository.InMemoryReadingRepository;

/** Plain unit tests for the overview, with real in-memory repositories. */
class OverviewServiceTest {

    private ReadingService readings;
    private OverviewService service;
    private long flat;

    @BeforeEach
    void setUp() {
        InMemoryHomeRepository homeRepo =
                new InMemoryHomeRepository(Clock.fixed(Instant.parse("2027-02-20T10:00:00Z"), ZoneOffset.UTC));
        InMemoryReadingRepository readingRepo = new InMemoryReadingRepository();
        HomeService homes = new HomeService(homeRepo, readingRepo);
        readings = new ReadingService(homeRepo, readingRepo);
        service = new OverviewService(homeRepo, readingRepo);
        flat = homes.create(new HomeRequest("Flat", null)).id();
    }

    private static ReadingRequest at(String time, double kw) {
        return new ReadingRequest(LocalDateTime.parse(time), kw);
    }

    /**
     * The same hourly averages written with a plain loop and two HashMaps
     * (sum and count per hour). Used only to check the stream version.
     */
    private static Map<Integer, Double> hourlyAveragesWithLoop(List<MeterReading> list) {
        Map<Integer, Double> sums = new HashMap<>();
        Map<Integer, Integer> counts = new HashMap<>();
        for (MeterReading r : list) {
            int hour = r.timestamp().getHour();
            sums.put(hour, sums.getOrDefault(hour, 0.0) + r.kw());
            counts.put(hour, counts.getOrDefault(hour, 0) + 1);
        }
        Map<Integer, Double> averages = new HashMap<>();
        for (int hour : sums.keySet()) {
            averages.put(hour, sums.get(hour) / counts.get(hour));
        }
        return averages;
    }

    @Test
    void loopAndStreamGiveTheSameHourlyAverages() {
        // Two weeks of 15-minute readings with random values, but a fixed seed
        // so the test gives the same data every run. Skip 3 am to leave a gap.
        Random random = new Random(42);
        List<MeterReading> list = new ArrayList<>();
        LocalDateTime t = LocalDateTime.parse("2025-01-01T00:00");
        for (int i = 0; i < 14 * 24 * 4; i++, t = t.plusMinutes(15)) {
            if (t.getHour() != 3) {
                list.add(new MeterReading(t, random.nextDouble() * 5));
            }
        }

        Map<Integer, Double> stream = OverviewService.hourlyAverages(list);
        Map<Integer, Double> loop = hourlyAveragesWithLoop(list);

        assertThat(stream.keySet()).isEqualTo(loop.keySet()).hasSize(23).doesNotContain(3);
        // averagingDouble adds up a little more carefully than "sum += x", so
        // compare with a tiny tolerance instead of exact equality.
        loop.forEach((hour, kw) -> assertThat(stream.get(hour)).isCloseTo(kw, within(1e-9)));
    }

    @Test
    void averagesEachHourAndFindsBusiestAndQuietest() {
        readings.add(flat, List.of(
                at("2025-01-01T07:00", 1.0), at("2025-01-01T07:30", 2.0),   // 7 am: 1.5
                at("2025-01-02T19:00", 4.0), at("2025-01-02T19:45", 5.0),   // 7 pm: 4.5
                at("2025-01-03T02:15", 0.2)));                               // 2 am: 0.2

        OverviewResponse o = service.overview(flat);

        assertThat(o.readings()).isEqualTo(5);
        assertThat(o.firstDay()).isEqualTo(LocalDate.parse("2025-01-01"));
        assertThat(o.lastDay()).isEqualTo(LocalDate.parse("2025-01-03"));
        assertThat(o.averageKw()).isEqualTo(2.44);
        assertThat(o.busiestHour()).isEqualTo(new HourlyAverage(19, 4.5));
        assertThat(o.quietestHour()).isEqualTo(new HourlyAverage(2, 0.2));
        assertThat(o.hours()).hasSize(24);
        assertThat(o.hours().get(7)).isEqualTo(new HourlyAverage(7, 1.5));
        assertThat(o.hours().get(12).kw()).isNull();
    }

    @Test
    void averagesAreRoundedToThreePlaces() {
        readings.add(flat, List.of(at("2025-01-01T08:00", 1.0), at("2025-01-01T08:15", 1.0),
                at("2025-01-01T08:30", 2.0)));

        assertThat(service.overview(flat).hours().get(8).kw()).isEqualTo(1.333);
    }

    @Test
    void aTieKeepsTheEarlierHour() {
        readings.add(flat, List.of(at("2025-01-01T09:00", 2.0), at("2025-01-01T21:00", 2.0)));

        OverviewResponse o = service.overview(flat);

        assertThat(o.busiestHour().hour()).isEqualTo(9);
        assertThat(o.quietestHour().hour()).isEqualTo(9);
    }

    @Test
    void monthsAreInCalendarOrderAndJoinedAcrossYears() {
        readings.add(flat, List.of(
                at("2024-12-10T10:00", 3.0),
                at("2025-01-10T10:00", 1.0), at("2026-01-10T10:00", 2.0)));   // two Januaries: 1.5

        assertThat(service.overview(flat).months())
                .containsExactly(new MonthlyAverage("Jan", 1.5), new MonthlyAverage("Dec", 3.0));
    }

    @Test
    void comparesWeekdaysWithWeekends() {
        readings.add(flat, List.of(
                at("2025-01-03T23:45", 1.0),                                  // Friday, last reading
                at("2025-01-04T00:00", 3.0), at("2025-01-05T23:45", 5.0),     // Saturday, Sunday
                at("2025-01-06T00:00", 2.0)));                                // Monday, first reading

        OverviewResponse o = service.overview(flat);

        assertThat(o.weekdayKw()).isEqualTo(1.5);
        assertThat(o.weekendKw()).isEqualTo(4.0);
    }

    @Test
    void weekdayOnlyReadingsHaveNoWeekendAverage() {
        readings.add(flat, List.of(at("2025-01-01T10:00", 1.0), at("2025-01-02T10:00", 2.0)));

        OverviewResponse o = service.overview(flat);

        assertThat(o.weekdayKw()).isEqualTo(1.5);
        assertThat(o.weekendKw()).isNull();
    }

    @Test
    void weekendOnlyReadingsHaveNoWeekdayAverage() {
        readings.add(flat, List.of(at("2025-01-04T10:00", 0.0)));

        OverviewResponse o = service.overview(flat);

        assertThat(o.weekdayKw()).isNull();
        assertThat(o.weekendKw()).isEqualTo(0.0);   // a real zero stays 0, it isn't "no data"
    }

    @Test
    void dailyKwhIsTheAveragePowerOver24Hours() {
        readings.add(flat, List.of(at("2025-01-01T08:00", 0.5), at("2025-01-01T20:00", 0.97)));

        assertThat(service.overview(flat).dailyKwh()).isEqualTo(17.6);   // 0.735 kW x 24 h = 17.64
    }

    @Test
    void percentileTakesThePointBetweenTwoValues() {
        double[] sorted = {1, 2, 3, 4};

        assertThat(OverviewService.percentile(sorted, 0.5)).isEqualTo(2.5);
        assertThat(OverviewService.percentile(sorted, 0.9)).isCloseTo(3.7, within(1e-9));
        assertThat(OverviewService.percentile(sorted, 1.0)).isEqualTo(4);
    }

    @Test
    void demandLevelsUseTheMedianAnd90thPercentileInAnyOrder() {
        readings.add(flat, List.of(
                at("2025-01-01T00:00", 5.0), at("2025-01-01T01:00", 1.0), at("2025-01-01T02:00", 4.0),
                at("2025-01-01T03:00", 2.0), at("2025-01-01T04:00", 3.0)));

        assertThat(service.overview(flat).levels()).isEqualTo(new DemandLevels(3.0, 4.6));
    }

    @Test
    void oneReadingIsItsOwnMedianAnd90thPercentile() {
        readings.add(flat, List.of(at("2025-01-01T10:00", 1.2)));

        assertThat(service.overview(flat).levels()).isEqualTo(new DemandLevels(1.2, 1.2));
    }

    @Test
    void homeWithNoReadingsGivesEmptyOverviewNotAnError() {
        OverviewResponse o = service.overview(flat);

        assertThat(o.readings()).isZero();
        assertThat(o.averageKw()).isNull();
        assertThat(o.busiestHour()).isNull();
        assertThat(o.quietestHour()).isNull();
        assertThat(o.firstDay()).isNull();
        assertThat(o.dailyKwh()).isNull();
        assertThat(o.weekdayKw()).isNull();
        assertThat(o.weekendKw()).isNull();
        assertThat(o.months()).isEmpty();
        assertThat(o.levels()).isNull();
        assertThat(o.hours()).hasSize(24).allSatisfy(h -> assertThat(h.kw()).isNull());
    }

    @Test
    void unknownHomeIsNotFound() {
        assertThatThrownBy(() -> service.overview(99)).isInstanceOf(HomeNotFoundException.class);
    }
}
