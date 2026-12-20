package com.bhuvan.energypulse.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * What the readings web page shows: the readings in the chosen range (at most
 * a page-full), how many matched, and the time span of everything stored.
 * first and last are null when the home has no readings yet.
 */
public record ReadingSummary(List<ReadingResponse> shown, int matched, int stored,
                             LocalDateTime first, LocalDateTime last) {
}
