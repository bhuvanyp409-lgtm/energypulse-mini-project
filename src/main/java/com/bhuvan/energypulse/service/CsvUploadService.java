package com.bhuvan.energypulse.service;

import java.io.IOException;
import java.io.InputStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.bhuvan.energypulse.dto.CsvUploadResponse;
import com.bhuvan.energypulse.dto.ParsedCsv;
import com.bhuvan.energypulse.dto.ReadingsAddedResponse;

/** Reads the whole file before saving, so a bad line never leaves half a file behind. */
@Service
public class CsvUploadService {

    private static final Logger log = LoggerFactory.getLogger(CsvUploadService.class);

    private final ReadingService readings;
    private final CsvReadingParser parser;

    public CsvUploadService(ReadingService readings, CsvReadingParser parser) {
        this.readings = readings;
        this.parser = parser;
    }

    public CsvUploadResponse upload(long homeId, InputStream file) throws IOException {
        readings.requireHome(homeId);
        ParsedCsv csv = parser.parse(file);
        ReadingsAddedResponse saved = readings.save(homeId, csv.readings());
        log.info("CSV upload for home {}: {} added, {} replaced, {} skipped",
                homeId, saved.added(), saved.replaced(), csv.skipped());
        return new CsvUploadResponse(homeId, saved.added(), saved.replaced(), csv.skipped(), saved.total());
    }
}
