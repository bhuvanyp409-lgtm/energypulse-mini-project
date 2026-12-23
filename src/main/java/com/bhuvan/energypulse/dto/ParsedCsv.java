package com.bhuvan.energypulse.dto;

import java.util.List;

import com.bhuvan.energypulse.model.MeterReading;

/** skipped counts rows that had no power value. */
public record ParsedCsv(List<MeterReading> readings, int skipped) {
}
