package com.urlshortener.util;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/**
 * Validates and normalizes destination URLs before they are stored.
 *
 * <p>Only absolute {@code http} and {@code https} URLs with a host are
 * accepted. Normalization gives equivalent spellings the same value so the
 * duplicate check behaves predictably: the scheme and host are lowercased,
 * the default port is dropped, and an empty path becomes {@code /}.
 */
public final class UrlNormalizer {

    public static final int MAX_LENGTH = 2048;

    private UrlNormalizer() {
    }

    public static String normalize(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Enter a URL to shorten.");
        }

        String trimmed = value.trim();
        if (trimmed.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("URL must be 2,048 characters or fewer.");
        }

        URI uri;
        try {
            uri = new URI(trimmed);
        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException(
                    "Enter a valid absolute http:// or https:// URL.",
                    exception
            );
        }

        String scheme = uri.getScheme();
        if (scheme == null) {
            throw new IllegalArgumentException(
                    "Enter a complete http:// or https:// URL."
            );
        }

        if (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https")) {
            throw new IllegalArgumentException(
                    "Only http:// and https:// links are supported."
            );
        }

        if (uri.isOpaque() || uri.getHost() == null || uri.getHost().isEmpty()) {
            throw new IllegalArgumentException(
                    "Enter a valid absolute http:// or https:// URL."
            );
        }

        if (uri.getRawUserInfo() != null) {
            throw new IllegalArgumentException(
                    "Links with usernames or passwords are not supported."
            );
        }

        String normalizedScheme = scheme.toLowerCase(Locale.ROOT);
        StringBuilder normalized = new StringBuilder(normalizedScheme)
                .append("://")
                .append(uri.getHost().toLowerCase(Locale.ROOT));

        int port = uri.getPort();
        if (port < -1 || port > 65535 || port == 0) {
            throw new IllegalArgumentException("Enter a valid URL port.");
        }

        boolean defaultPort = ("http".equals(normalizedScheme) && port == 80)
                || ("https".equals(normalizedScheme) && port == 443);
        if (port != -1 && !defaultPort) {
            normalized.append(':').append(port);
        }

        String path = uri.getRawPath();
        normalized.append(path == null || path.isEmpty() ? "/" : path);

        if (uri.getRawQuery() != null) {
            normalized.append('?').append(uri.getRawQuery());
        }

        if (uri.getRawFragment() != null) {
            normalized.append('#').append(uri.getRawFragment());
        }

        String result = normalized.toString();
        if (result.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("URL must be 2,048 characters or fewer.");
        }

        return result;
    }
}
