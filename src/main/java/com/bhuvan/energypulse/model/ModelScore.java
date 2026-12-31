package com.bhuvan.energypulse.model;

import java.time.Instant;

/** Scores on readings the model wasn't trained on. r2 is null if those readings are all the same. */
public record ModelScore(ForecastModel model, int trainRows, int testRows, Double r2, double mae, double rmse,
                         Instant trainedAt) {
}
