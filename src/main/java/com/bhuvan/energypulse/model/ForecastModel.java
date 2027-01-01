package com.bhuvan.energypulse.model;

public enum ForecastModel {

    LINEAR_REGRESSION("Linear regression"),
    GRADIENT_BOOSTING("Gradient boosting");

    private final String label;

    ForecastModel(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
