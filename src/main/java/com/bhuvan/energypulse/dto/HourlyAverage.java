package com.bhuvan.energypulse.dto;

/** kw is null when that hour has no readings. */
public record HourlyAverage(int hour, Double kw) {
}
