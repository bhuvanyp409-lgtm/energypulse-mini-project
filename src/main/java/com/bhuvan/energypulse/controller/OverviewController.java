package com.bhuvan.energypulse.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.bhuvan.energypulse.dto.OverviewResponse;
import com.bhuvan.energypulse.service.OverviewService;

/**
 * HTTP layer for a home's usage overview.
 *
 *   GET /api/homes/{id}/overview    hourly and monthly averages, weekday vs weekend,
 *                                   daily kWh, demand levels                      200, 404
 *
 * A home with no readings still gets 200: the overview is just empty (nulls),
 * because "no data yet" is a normal state, not a client mistake.
 */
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
