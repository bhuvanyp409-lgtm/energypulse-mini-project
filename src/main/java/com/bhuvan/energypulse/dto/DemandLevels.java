package com.bhuvan.energypulse.dto;

/** Demand in kW: low is below the home's median, high is from its 90th percentile up. */
public record DemandLevels(double lowBelow, double highFrom) {
}
