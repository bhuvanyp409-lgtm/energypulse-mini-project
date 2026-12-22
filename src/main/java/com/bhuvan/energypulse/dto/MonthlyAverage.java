package com.bhuvan.energypulse.dto;

/**
 * The average power for one month of the year, e.g. ("Jan", 0.82).
 *
 * Months are months of the year, not dates: January 2025 and January 2026 are
 * averaged together, because the question is "which season uses the most?".
 */
public record MonthlyAverage(String month, double kw) {
}
