package com.urlshortener.dto;

import java.time.LocalDateTime;

public record UrlResponse(
        Long id,
        String longUrl,
        String shortUrl,
        Long noOfClicks,
        LocalDateTime expirationTime,
        boolean expired
) {
}
