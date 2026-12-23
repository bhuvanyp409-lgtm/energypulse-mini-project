package com.bhuvan.energypulse.controller;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import com.bhuvan.energypulse.dto.CsvUploadResponse;
import com.bhuvan.energypulse.dto.ReadingRequest;
import com.bhuvan.energypulse.dto.ReadingResponse;
import com.bhuvan.energypulse.dto.ReadingsAddedResponse;
import com.bhuvan.energypulse.service.CsvUploadService;
import com.bhuvan.energypulse.service.ReadingService;

/**
 * HTTP layer for a home's meter readings. The home id is in the path, so a
 * reading always belongs to exactly one home.
 *
 *   POST /api/homes/{id}/readings                 add a JSON list     201, 400, 404
 *   POST /api/homes/{id}/readings/csv             upload a CSV file   201, 400, 404, 413
 *   GET  /api/homes/{id}/readings?from=&to=       readings, oldest first   200, 400, 404
 *
 * List<@Valid ReadingRequest>: the @Valid inside the generic type checks every
 * element. Spring runs these "method validation" checks itself and reports
 * failures as HandlerMethodValidationException (see GlobalExceptionHandler).
 */
@RestController
@RequestMapping("/api/homes/{homeId}/readings")
public class ReadingController {

    /** Bigger files go through the CSV upload, not one JSON body. */
    static final int MAX_PER_REQUEST = 10_000;

    private final ReadingService service;
    private final CsvUploadService uploads;

    public ReadingController(ReadingService service, CsvUploadService uploads) {
        this.service = service;
        this.uploads = uploads;
    }

    @PostMapping
    public ResponseEntity<ReadingsAddedResponse> add(
            @PathVariable long homeId,
            @RequestBody
            @NotEmpty(message = "Send at least one reading.")
            @Size(max = MAX_PER_REQUEST, message = "Send at most 10000 readings at once; upload a CSV for more.")
            List<@Valid ReadingRequest> readings) {
        ReadingsAddedResponse result = service.add(homeId, readings);
        return ResponseEntity.created(URI.create("/api/homes/" + homeId + "/readings")).body(result);
    }

    /** The file arrives as a form part named "file"; try-with-resources closes it even when a line is bad. */
    @PostMapping("/csv")
    public ResponseEntity<CsvUploadResponse> upload(@PathVariable long homeId, @RequestParam MultipartFile file)
            throws IOException {
        try (InputStream in = file.getInputStream()) {
            CsvUploadResponse result = uploads.upload(homeId, in);
            return ResponseEntity.created(URI.create("/api/homes/" + homeId + "/readings")).body(result);
        }
    }

    /** from and to are dates like 2025-01-31; both optional and both inclusive. */
    @GetMapping
    public List<ReadingResponse> list(
            @PathVariable long homeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.list(homeId, from, to);
    }
}
