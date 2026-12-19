package com.bhuvan.energypulse.dto;

import java.time.Instant;

import com.bhuvan.energypulse.model.Home;

/**
 * What the API sends back. Keeping it separate from Home means we can change
 * how homes are stored without changing the JSON clients rely on.
 */
public record HomeResponse(long id, String name, String city, Instant createdAt) {

    public static HomeResponse from(Home home) {
        return new HomeResponse(home.getId(), home.getName(), home.getCity(), home.getCreatedAt());
    }
}
