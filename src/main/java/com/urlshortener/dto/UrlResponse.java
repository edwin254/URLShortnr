package com.urlshortener.dto;

import java.time.Instant;

public record UrlResponse(
        Long id,
        String longUrl,
        String shortUrl,
        Long noOfClicks,
        Instant expirationTime,
        boolean expired
) {
}
