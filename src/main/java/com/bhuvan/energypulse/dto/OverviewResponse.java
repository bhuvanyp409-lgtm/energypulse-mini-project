package com.bhuvan.energypulse.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * hours always has 24 entries; months only those with readings.
 * Averages are null when there are no readings to work them out from.
 */
public record OverviewResponse(long homeId, int readings, LocalDate firstDay, LocalDate lastDay,
                               Double averageKw, Double dailyKwh, HourlyAverage busiestHour,
                               HourlyAverage quietestHour, Double weekdayKw, Double weekendKw,
                               DemandLevels levels, List<HourlyAverage> hours,
                               List<MonthlyAverage> months) {
}
