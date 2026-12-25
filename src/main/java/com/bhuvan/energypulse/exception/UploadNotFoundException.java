package com.bhuvan.energypulse.exception;

public class UploadNotFoundException extends RuntimeException {

    public UploadNotFoundException(long id) {
        super("No upload with id " + id + " for this home.");
    }
}
