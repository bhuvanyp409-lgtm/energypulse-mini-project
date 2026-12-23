package com.bhuvan.energypulse.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import com.bhuvan.energypulse.model.MeterReading;

/** kw is a Double so that a missing value is null and @NotNull can catch it. */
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
