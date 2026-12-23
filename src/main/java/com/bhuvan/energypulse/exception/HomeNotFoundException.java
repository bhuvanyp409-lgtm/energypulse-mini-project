package com.bhuvan.energypulse.exception;

public class HomeNotFoundException extends RuntimeException {

    public HomeNotFoundException(long id) {
        super("No home with id " + id + ".");
    }
}
