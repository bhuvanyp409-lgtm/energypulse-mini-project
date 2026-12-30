package com.bhuvan.energypulse.dto;

import java.time.LocalDateTime;

import org.springframework.data.domain.Page;

/** What the readings page shows. first and last are null when there are no readings. */
public record ReadingSummary(Page<ReadingResponse> page, int stored, LocalDateTime first, LocalDateTime last) {
}
