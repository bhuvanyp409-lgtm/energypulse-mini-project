package com.bhuvan.energypulse.model;

/** What a model sees for one reading, and the kW it should predict. weekday is 1 for Monday to 7 for Sunday. */
public record FeatureRow(int hour, int month, int weekday, double previousHourKw, double kw) {
}
