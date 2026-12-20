package com.bhuvan.energypulse.exception;

import java.time.LocalDate;

/**
 * Thrown when a reading search asks for a range that ends before it starts,
 * like ?from=2025-03-01&to=2025-01-01. The client can fix it, so it becomes a
 * 400 Bad Request, not a 500.
 */
public class InvalidDateRangeException extends RuntimeException {

    public InvalidDateRangeException(LocalDate from, LocalDate to) {
        super("'from' (" + from + ") is after 'to' (" + to + "). Swap them, or leave one out.");
    }
}
