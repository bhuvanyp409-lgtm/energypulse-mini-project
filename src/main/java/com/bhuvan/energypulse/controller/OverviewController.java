package com.bhuvan.energypulse.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.bhuvan.energypulse.dto.OverviewResponse;
import com.bhuvan.energypulse.service.OverviewService;

/** JSON API for a home's usage overview. A home with no readings gets an empty one, not a 404. */
@RestController
public class OverviewController {

    private final OverviewService service;

    public OverviewController(OverviewService service) {
        this.service = service;
    }

    @GetMapping("/api/homes/{homeId}/overview")
    public OverviewResponse overview(@PathVariable long homeId) {
        return service.overview(homeId);
    }
}
