package com.urlshortener.util;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts a short code from the URL shapes the service exposes:
 * a bare code, /r/{code}, /api/urls/r/{code}, or a full URL containing one.
 */
public final class ShortUrlParser {

    private static final Pattern[] SHORT_URL_PATTERNS = {
            Pattern.compile("/r/([A-Za-z0-9-]{1,20})(?:[/?#]|$)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("/api/urls/(?:r/)?([A-Za-z0-9-]{1,20})(?:[/?#]|$)", Pattern.CASE_INSENSITIVE)
    };

    private static final Pattern BARE_CODE =
            Pattern.compile("^[A-Za-z0-9-]{1,20}$");

    private ShortUrlParser() {
    }

    public static Optional<String> extractCode(String value) {
        if (value == null) {
            return Optional.empty();
        }

        String input = value.trim();
        if (input.isEmpty()) {
            return Optional.empty();
        }

        for (Pattern pattern : SHORT_URL_PATTERNS) {
            Matcher matcher = pattern.matcher(input);
            if (matcher.find()) {
                return Optional.of(matcher.group(1));
            }
        }

        if (BARE_CODE.matcher(input).matches()) {
            return Optional.of(input);
        }

        return Optional.empty();
    }
}
