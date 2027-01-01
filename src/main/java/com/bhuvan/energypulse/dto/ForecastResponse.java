package com.bhuvan.energypulse.dto;

import java.time.LocalDate;

/** kw is the average for that hour, and dailyKwh the forecast for the whole day. mae is the model's average miss in kW. */
public record ForecastResponse(LocalDate date, int hour, double kw, double dailyKwh, double mae) {
}
