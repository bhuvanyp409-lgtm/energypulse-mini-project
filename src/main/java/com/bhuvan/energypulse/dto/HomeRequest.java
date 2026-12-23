package com.bhuvan.energypulse.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record HomeRequest(
        @NotBlank(message = "Enter a name for this home.")
        @Size(max = 80, message = "Keep the name under 80 characters.")
        String name,

        @Size(max = 80, message = "Keep the city under 80 characters.")
        String city) {
}
