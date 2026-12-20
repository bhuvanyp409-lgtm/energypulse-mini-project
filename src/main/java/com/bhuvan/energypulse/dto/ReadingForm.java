package com.bhuvan.energypulse.dto;

import java.time.LocalDateTime;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * The "Add a reading" form on a home's readings page. Getters and setters
 * because Thymeleaf binds through them; same rules as ReadingRequest.
 *
 * @DateTimeFormat tells Spring how to read the text from the browser's
 * datetime-local box ("2025-01-01T19:30") into a LocalDateTime.
 */
public class ReadingForm {

    @NotNull(message = "Pick the date and time of the reading.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime timestamp;

    @NotNull(message = "Enter the power in kW.")
    @PositiveOrZero(message = "Power can't be negative.")
    private Double kw;

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public Double getKw() {
        return kw;
    }

    public void setKw(Double kw) {
        this.kw = kw;
    }

    public ReadingRequest toRequest() {
        return new ReadingRequest(timestamp, kw);
    }
}
