package com.bhuvan.energypulse.service;

import java.io.IOException;
import java.io.InputStream;

import org.springframework.stereotype.Service;

import com.bhuvan.energypulse.dto.CsvUploadResponse;
import com.bhuvan.energypulse.dto.ParsedCsv;
import com.bhuvan.energypulse.dto.ReadingsAddedResponse;

/**
 * Loads a CSV file into a home. The whole file is read before anything is
 * saved, so a mistake on the last line doesn't leave half a file behind.
 *
 * Takes an InputStream rather than a MultipartFile, so the service doesn't
 * depend on the web and tests can pass in plain text.
 */
@Service
public class CsvUploadService {

    private final ReadingService readings;
    private final CsvReadingParser parser;

    public CsvUploadService(ReadingService readings, CsvReadingParser parser) {
        this.readings = readings;
        this.parser = parser;
    }

    public CsvUploadResponse upload(long homeId, InputStream file) throws IOException {
        readings.requireHome(homeId); // before reading what could be a big file
        ParsedCsv csv = parser.parse(file);
        ReadingsAddedResponse saved = readings.save(homeId, csv.readings());
        return new CsvUploadResponse(homeId, saved.added(), saved.replaced(), csv.skipped(), saved.total());
    }
}
