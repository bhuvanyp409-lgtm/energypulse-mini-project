package com.bhuvan.energypulse.dto;

/** replaced counts readings whose time was already stored. */
public record ReadingsAddedResponse(long homeId, int added, int replaced, int total) {
}
