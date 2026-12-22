package com.bhuvan.energypulse.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * A home's usage overview, as the API sends it.
 *
 * hours always has 24 entries (0..23), so a client can draw a daily pattern
 * without checking which hours are missing. months only has the months that
 * have readings, January first.
 *
 * firstDay, lastDay, averageKw, dailyKwh, busiestHour, quietestHour and levels are
 * null when the home has no readings yet. weekdayKw or weekendKw is also null when
 * the readings don't cover that kind of day.
 */
public record OverviewResponse(long homeId, int readings, LocalDate firstDay, LocalDate lastDay,
                               Double averageKw, Double dailyKwh, HourlyAverage busiestHour,
                               HourlyAverage quietestHour, Double weekdayKw, Double weekendKw,
                               DemandLevels levels, List<HourlyAverage> hours,
                               List<MonthlyAverage> months) {
}
