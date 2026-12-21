package com.bhuvan.energypulse.dto;

/**
 * The average power for one hour of the day (0 = midnight to 1 am).
 *
 * kw is a Double, not a double, so it can be null: an hour with no readings
 * has no average, and 0.0 would wrongly say "used no power".
 */
public record HourlyAverage(int hour, Double kw) {
}
