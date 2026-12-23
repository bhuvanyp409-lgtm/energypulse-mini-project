package com.bhuvan.energypulse.exception;

import java.time.LocalDate;

public class InvalidDateRangeException extends RuntimeException {

    public InvalidDateRangeException(LocalDate from, LocalDate to) {
        super("'from' (" + from + ") is after 'to' (" + to + "). Swap them, or leave one out.");
    }
}
