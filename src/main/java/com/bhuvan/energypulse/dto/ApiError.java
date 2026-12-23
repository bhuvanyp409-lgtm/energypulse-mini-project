package com.bhuvan.energypulse.dto;

import java.util.Map;

/** The JSON body of every error. */
public record ApiError(int status, String message, Map<String, String> fields) {

    public static ApiError of(int status, String message) {
        return new ApiError(status, message, Map.of());
    }
}
