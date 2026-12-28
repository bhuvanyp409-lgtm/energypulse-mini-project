package com.bhuvan.energypulse.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** A home has one reading per time. */
@Embeddable
public record ReadingId(Long homeId, @Column(name = "ts") LocalDateTime timestamp) {
}
