package com.bhuvan.energypulse.dto;

import java.util.List;

import com.bhuvan.energypulse.model.MeterReading;

/** What was found in a CSV file: its readings, and how many rows had no power value. */
public record ParsedCsv(List<MeterReading> readings, int skipped) {
}
