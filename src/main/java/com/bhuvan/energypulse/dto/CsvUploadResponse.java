package com.bhuvan.energypulse.dto;

/**
 * The reply to a CSV upload. replaced counts rows whose time was already
 * stored (or came twice in the file); skipped counts rows with no power value.
 */
public record CsvUploadResponse(long homeId, int added, int replaced, int skipped, int total) {
}
