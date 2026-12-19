package com.bhuvan.energypulse.common;

import java.util.Map;

/**
 * The JSON body for every error, so clients always find the same fields:
 * { "status": 400, "message": "...", "fields": { "name": "..." } }
 */
public record ApiError(int status, String message, Map<String, String> fields) {

    public static ApiError of(int status, String message) {
        return new ApiError(status, message, Map.of());
    }
}
