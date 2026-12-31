package com.bhuvan.energypulse.exception;

public class NotEnoughReadingsException extends RuntimeException {

    public NotEnoughReadingsException(int usable, int needed) {
        super("Training needs at least " + needed + " readings that have another reading in the hour before them. "
                + "This home has " + usable + ".");
    }
}
