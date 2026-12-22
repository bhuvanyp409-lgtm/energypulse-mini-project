package com.bhuvan.energypulse.dto;

/**
 * What counts as low, moderate and high demand for this home, in kW.
 *
 * Below lowBelow (the median) is low, from highFrom (the 90th percentile) up is
 * high, and anything between is moderate. They come from the home's own
 * readings, because 2 kW is a lot for a small flat but normal for a big house.
 */
public record DemandLevels(double lowBelow, double highFrom) {
}
