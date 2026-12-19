package com.bhuvan.energypulse.exception;

/**
 * Unchecked (extends RuntimeException) because a missing home is something the
 * caller can't fix by catching it here; the global handler turns it into a 404.
 */
public class HomeNotFoundException extends RuntimeException {

    public HomeNotFoundException(long id) {
        super("No home with id " + id + ".");
    }
}
