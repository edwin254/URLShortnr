package com.urlshortener.dto;

import java.time.LocalDateTime;

public record ClickStatsResponse(
        String shortCode,
        String longUrl,
        Long clicks,
        LocalDateTime expirationTime,
        boolean expired
) {
}
