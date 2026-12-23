package com.bhuvan.energypulse.dto;

import java.time.Instant;

import com.bhuvan.energypulse.model.Home;

public record HomeResponse(long id, String name, String city, Instant createdAt) {

    public static HomeResponse from(Home home) {
        return new HomeResponse(home.getId(), home.getName(), home.getCity(), home.getCreatedAt());
    }
}
