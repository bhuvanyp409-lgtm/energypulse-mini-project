package com.bhuvan.energypulse.dto;

/**
 * The reply to adding readings.
 *
 * replaced counts readings whose time was already stored: a meter has one
 * value per moment, so sending the same time again overwrites the old value
 * instead of creating a duplicate.
 */
public record ReadingsAddedResponse(long homeId, int added, int replaced, int total) {
}
