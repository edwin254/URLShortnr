package com.urlshortener.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record CreateUrlRequest(

        @NotBlank(message = "Enter a URL to shorten.")
        @Size(max = 2048, message = "URL must be 2,048 characters or fewer.")
        String longUrl,

        @Pattern(
                regexp = "^$|^[A-Za-z0-9-]{3,20}$",
                message = "Short codes use 3–20 letters, numbers, or hyphens."
        )
        String customShortCode,

        @Future(message = "Expiration must be in the future.")
        Instant expirationTime
) {
}
