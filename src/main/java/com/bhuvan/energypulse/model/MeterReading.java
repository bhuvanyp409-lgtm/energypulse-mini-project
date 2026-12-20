package com.bhuvan.energypulse.model;

import java.time.LocalDateTime;

/**
 * One meter reading: the average power (kW) the home drew at a moment.
 *
 * A record, because a reading never changes once taken: Java writes the
 * constructor, accessors, equals(), hashCode() and toString() for us.
 *
 * LocalDateTime (no time zone) because a meter reports its own wall-clock time,
 * and "7 pm" should mean 7 pm in that home wherever the server runs.
 */
public record MeterReading(LocalDateTime timestamp, double kw) {
}
