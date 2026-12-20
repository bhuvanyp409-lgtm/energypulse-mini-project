package com.bhuvan.energypulse.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import com.bhuvan.energypulse.model.MeterReading;

/**
 * One reading in the JSON list a client sends:
 * { "timestamp": "2025-01-01T00:15", "kw": 0.69 }
 *
 * kw is a Double (not double) so a missing value arrives as null and @NotNull
 * can report it, instead of silently becoming 0.0.
 */
public record ReadingRequest(
        @NotNull(message = "Give the time of the reading, like 2025-01-01T00:15.")
        LocalDateTime timestamp,

        @NotNull(message = "Give the power in kW.")
        @PositiveOrZero(message = "Power can't be negative.")
        Double kw) {

    public MeterReading toReading() {
        return new MeterReading(timestamp, kw);
    }
}
