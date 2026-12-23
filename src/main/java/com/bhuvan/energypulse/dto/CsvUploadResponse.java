package com.bhuvan.energypulse.dto;

/** skipped counts rows that had no power value. */
public record CsvUploadResponse(long homeId, int added, int replaced, int skipped, int total) {
}
