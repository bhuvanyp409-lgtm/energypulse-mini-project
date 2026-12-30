package com.bhuvan.energypulse.controller;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import io.swagger.v3.oas.annotations.responses.ApiResponse;

import com.bhuvan.energypulse.dto.UploadJobResponse;
import com.bhuvan.energypulse.service.UploadJobService;

/** JSON API for uploads that run in the background. */
@RestController
@RequestMapping("/api/homes/{homeId}/uploads")
public class UploadJobController {

    private final UploadJobService service;

    public UploadJobController(UploadJobService service) {
        this.service = service;
    }

    @PostMapping
    @ApiResponse(responseCode = "202", useReturnTypeSchema = true)
    public ResponseEntity<UploadJobResponse> submit(@PathVariable long homeId, @RequestParam MultipartFile file)
            throws IOException {
        try (InputStream in = file.getInputStream()) {
            UploadJobResponse job = service.submit(homeId, in);
            return ResponseEntity.accepted()
                    .location(URI.create("/api/homes/" + homeId + "/uploads/" + job.id())).body(job);
        }
    }

    @GetMapping("/{id}")
    public UploadJobResponse get(@PathVariable long homeId, @PathVariable long id) {
        return service.get(homeId, id);
    }
}
