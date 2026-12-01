package com.urlshortener.dto;

import java.time.Instant;

public record ClickStatsResponse(
        String shortCode,
        String longUrl,
        Long clicks,
        Instant expirationTime,
        boolean expired
) {
}
