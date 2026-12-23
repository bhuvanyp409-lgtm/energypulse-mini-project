package com.bhuvan.energypulse.dto;

import java.time.LocalDateTime;

import com.bhuvan.energypulse.model.MeterReading;

public record ReadingResponse(LocalDateTime timestamp, double kw) {

    public static ReadingResponse from(MeterReading reading) {
        return new ReadingResponse(reading.timestamp(), reading.kw());
    }
}
