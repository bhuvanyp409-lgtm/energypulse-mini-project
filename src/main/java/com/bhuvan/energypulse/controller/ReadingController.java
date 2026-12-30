package com.bhuvan.energypulse.controller;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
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

import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import com.bhuvan.energypulse.dto.CsvUploadResponse;
import com.bhuvan.energypulse.dto.ReadingRequest;
import com.bhuvan.energypulse.dto.ReadingResponse;
import com.bhuvan.energypulse.dto.ReadingsAddedResponse;
import com.bhuvan.energypulse.service.CsvUploadService;
import com.bhuvan.energypulse.service.ReadingService;

/** JSON API for a home's meter readings. */
@RestController
@RequestMapping("/api/homes/{homeId}/readings")
public class ReadingController {

    static final int MAX_PER_REQUEST = 10_000;

    private final ReadingService service;
    private final CsvUploadService uploads;

    public ReadingController(ReadingService service, CsvUploadService uploads) {
        this.service = service;
        this.uploads = uploads;
    }

    @PostMapping
    @ApiResponse(responseCode = "201", useReturnTypeSchema = true)
    public ResponseEntity<ReadingsAddedResponse> add(
            @PathVariable long homeId,
            @RequestBody
            @NotEmpty(message = "Send at least one reading.")
            @Size(max = MAX_PER_REQUEST, message = "Send at most 10000 readings at once; upload a CSV for more.")
            List<@Valid ReadingRequest> readings) {
        ReadingsAddedResponse result = service.add(homeId, readings);
        return ResponseEntity.created(URI.create("/api/homes/" + homeId + "/readings")).body(result);
    }

    @PostMapping("/csv")
    @ApiResponse(responseCode = "201", useReturnTypeSchema = true)
    public ResponseEntity<CsvUploadResponse> upload(@PathVariable long homeId, @RequestParam MultipartFile file)
            throws IOException {
        try (InputStream in = file.getInputStream()) {
            CsvUploadResponse result = uploads.upload(homeId, in);
            return ResponseEntity.created(URI.create("/api/homes/" + homeId + "/readings")).body(result);
        }
    }

    /** Both dates are optional and inclusive. */
    @GetMapping
    public ResponseEntity<List<ReadingResponse>> list(
            @PathVariable long homeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @ParameterObject Pageable pageable) {
        return PagedList.of(service.list(homeId, from, to, pageable));
    }
}
