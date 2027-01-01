package com.bhuvan.energypulse.model;

import java.util.List;

/** The result of one training: the model used for forecasts, and the scores of every model. */
public record TrainedModels(Forecaster forecaster, List<ModelScore> scores) {
}
