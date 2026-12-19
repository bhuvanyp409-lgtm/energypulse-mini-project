package com.bhuvan.energypulse.home.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * What a client sends to create or update a home. A record: immutable, with
 * name() and city() accessors generated for us.
 */
public record HomeRequest(
        @NotBlank(message = "Enter a name for this home.")
        @Size(max = 80, message = "Keep the name under 80 characters.")
        String name,

        @Size(max = 80, message = "Keep the city under 80 characters.")
        String city) {
}
