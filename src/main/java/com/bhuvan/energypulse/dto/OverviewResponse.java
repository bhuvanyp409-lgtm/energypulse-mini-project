package com.bhuvan.energypulse.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * A home's usage overview, as the API sends it.
 *
 * hours always has 24 entries (0..23), so a client can draw a daily pattern
 * without checking which hours are missing. firstDay, lastDay, averageKw,
 * busiestHour and quietestHour are null when the home has no readings yet.
 */
public record OverviewResponse(long homeId, int readings, LocalDate firstDay, LocalDate lastDay,
                               Double averageKw, HourlyAverage busiestHour, HourlyAverage quietestHour,
                               List<HourlyAverage> hours) {
}
