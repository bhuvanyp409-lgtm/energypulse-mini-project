package com.bhuvan.energypulse.controller;

import java.time.LocalDate;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bhuvan.energypulse.dto.ForecastResponse;
import com.bhuvan.energypulse.service.ModelService;

/** JSON API for a home's forecast for one hour of any day. */
@RestController
public class ForecastController {

    private final ModelService service;

    public ForecastController(ModelService service) {
        this.service = service;
    }

    @GetMapping("/api/homes/{homeId}/forecast")
    public ForecastResponse forecast(
            @PathVariable long homeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam
            @Min(value = 0, message = "Use an hour from 0 to 23.")
            @Max(value = 23, message = "Use an hour from 0 to 23.")
            int hour) {
        return service.forecast(homeId, date, hour);
    }
}
