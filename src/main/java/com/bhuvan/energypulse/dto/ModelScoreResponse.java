package com.bhuvan.energypulse.dto;

import java.time.Instant;

import com.bhuvan.energypulse.model.ForecastModel;
import com.bhuvan.energypulse.model.ModelScore;

/** mae and rmse are in kW. r2 is null if the test readings are all the same. */
public record ModelScoreResponse(ForecastModel model, int trainRows, int testRows, Double r2, double mae,
                                 double rmse, Instant trainedAt) {

    public static ModelScoreResponse from(ModelScore score) {
        return new ModelScoreResponse(score.model(), score.trainRows(), score.testRows(),
                score.r2() == null ? null : round(score.r2()), round(score.mae()), round(score.rmse()),
                score.trainedAt());
    }

    private static double round(double value) {
        return Math.round(value * 10_000) / 10_000.0;
    }
}
