package com.bhuvan.energypulse.dto;

import java.time.LocalDateTime;

import com.bhuvan.energypulse.model.MeterReading;

/** One reading as the API sends it back. */
public record ReadingResponse(LocalDateTime timestamp, double kw) {

    public static ReadingResponse from(MeterReading reading) {
        return new ReadingResponse(reading.timestamp(), reading.kw());
    }
}
