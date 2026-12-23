package com.bhuvan.energypulse.model;

import java.time.LocalDateTime;

/** Average power at a moment, in the home's own local time. */
public record MeterReading(LocalDateTime timestamp, double kw) {
}
