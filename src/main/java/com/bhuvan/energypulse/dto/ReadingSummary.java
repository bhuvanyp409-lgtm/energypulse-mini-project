package com.bhuvan.energypulse.dto;

import java.time.LocalDateTime;
import java.util.List;

/** What the readings page shows. first and last are null when there are no readings. */
public record ReadingSummary(List<ReadingResponse> shown, int matched, int stored,
                             LocalDateTime first, LocalDateTime last) {
}
