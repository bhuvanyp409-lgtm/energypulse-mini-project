package com.bhuvan.energypulse.exception;

public class UploadQueueFullException extends RuntimeException {

    public UploadQueueFullException() {
        super("Too many uploads are waiting. Try again in a minute.");
    }
}
