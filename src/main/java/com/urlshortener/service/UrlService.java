package com.urlshortener.service;

import com.urlshortener.dto.CreateUrlRequest;
import com.urlshortener.dto.ClickStatsResponse;
import com.urlshortener.dto.UrlResponse;
import com.urlshortener.entity.Url;
import com.urlshortener.exception.ApiException;
import com.urlshortener.repository.UrlRepository;
import com.urlshortener.util.ShortUrlParser;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.URISyntaxException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;

@Service
public class UrlService {

    private static final char[] ALPHABET =
            "23456789abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ".toCharArray();
    private static final int CODE_LENGTH = 7;
    private static final int MAX_GENERATION_ATTEMPTS = 10;

    private final UrlRepository urlRepository;
    private final SecureRandom random = new SecureRandom();

    public UrlService(UrlRepository urlRepository) {
        this.urlRepository = urlRepository;
    }

    @Transactional
    public CreateResult createShortUrl(CreateUrlRequest request) {
        String longUrl = normalizeLongUrl(request.longUrl());
        LocalDateTime expirationTime = request.expirationTime();

        if (expirationTime != null && expirationTime.isBefore(LocalDateTime.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Expiration must be in the future.");
        }

        if (isExistingShortLink(longUrl)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "That URL is already a short link. Paste the original destination instead."
            );
        }

        Optional<Url> existing = urlRepository.findFirstByLongUrl(longUrl);
        if (existing.isPresent()) {
            return new CreateResult(toResponse(existing.get()), false);
        }

        String requestedCode = request.customShortCode() == null
                ? ""
                : request.customShortCode().trim();

        String shortUrl;
        if (requestedCode.isEmpty()) {
            shortUrl = generateUniqueShortUrl();
        } else {
            if (!isShortUrlUnique(requestedCode)) {
                throw new ApiException(
                        HttpStatus.CONFLICT,
                        "That short code is already taken. Try another one."
                );
            }
            shortUrl = requestedCode;
        }

        Url url = Url.builder()
                .longUrl(longUrl)
                .shortUrl(shortUrl)
                .noOfClicks(0L)
                .expirationTime(expirationTime)
                .build();

        try {
            Url saved = urlRepository.save(url);
            return new CreateResult(toResponse(saved), true);
        } catch (DataIntegrityViolationException exception) {
            Optional<Url> duplicate = urlRepository.findFirstByLongUrl(longUrl);
            if (duplicate.isPresent()) {
                return new CreateResult(toResponse(duplicate.get()), false);
            }

            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "That short code is already taken. Try another one."
            );
        }
    }

    @Transactional(readOnly = true)
    public UrlResponse getUrlInformation(String shortUrl) {
        return toResponse(findByShortUrl(shortUrl));
    }

    @Transactional(readOnly = true)
    public ClickStatsResponse getClickStats(String shortUrlInput) {
        String shortCode = ShortUrlParser.extractCode(shortUrlInput)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "Paste a short code or a link ending in /r/{code}."
                ));

        Url url = findByShortUrl(shortCode);

        return new ClickStatsResponse(
                url.getShortUrl(),
                url.getLongUrl(),
                url.getNoOfClicks(),
                url.getExpirationTime(),
                isExpired(url)
        );
    }

    @Transactional
    public String trackClick(String shortUrl) {
        Url url = findByShortUrl(shortUrl);

        if (isExpired(url)) {
            throw new ApiException(HttpStatus.GONE, "This short link has expired.");
        }

        urlRepository.incrementClicks(url.getShortUrl());
        return url.getLongUrl();
    }

    @Transactional(readOnly = true)
    public boolean isShortUrlUnique(String shortUrl) {
        return !urlRepository.existsByShortUrl(shortUrl);
    }

    public String generateUniqueShortUrl() {
        for (int attempt = 0; attempt < MAX_GENERATION_ATTEMPTS; attempt++) {
            String candidate = randomCode();
            if (isShortUrlUnique(candidate)) {
                return candidate;
            }
        }

        throw new ApiException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Could not generate a unique short code. Please try again."
        );
    }

    private String randomCode() {
        StringBuilder builder = new StringBuilder(CODE_LENGTH);
        for (int index = 0; index < CODE_LENGTH; index++) {
            builder.append(ALPHABET[random.nextInt(ALPHABET.length)]);
        }
        return builder.toString();
    }

    private Url findByShortUrl(String shortUrl) {
        return urlRepository.findByShortUrl(shortUrl)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "No short link matches that code."
                ));
    }

    private boolean isExpired(Url url) {
        return url.getExpirationTime() != null
                && url.getExpirationTime().isBefore(LocalDateTime.now());
    }

    private UrlResponse toResponse(Url url) {
        return new UrlResponse(
                url.getId(),
                url.getLongUrl(),
                url.getShortUrl(),
                url.getNoOfClicks(),
                url.getExpirationTime(),
                isExpired(url)
        );
    }

    private boolean isExistingShortLink(String longUrl) {
        return ShortUrlParser.extractCode(longUrl)
                .filter(code -> !code.equals(longUrl))
                .map(urlRepository::existsByShortUrl)
                .orElse(false);
    }

    private String normalizeLongUrl(String value) {
        String trimmed = value.trim();

        try {
            URI uri = new URI(trimmed);
            String scheme = uri.getScheme();
            String host = uri.getHost();

            if (scheme == null || host == null) {
                return trimmed;
            }

            StringBuilder normalized = new StringBuilder(scheme.toLowerCase(Locale.ROOT))
                    .append("://");

            if (uri.getRawUserInfo() != null) {
                normalized.append(uri.getRawUserInfo()).append('@');
            }

            normalized.append(host.toLowerCase(Locale.ROOT));

            if (uri.getPort() != -1) {
                normalized.append(':').append(uri.getPort());
            }

            String path = uri.getRawPath();
            normalized.append(path == null || path.isEmpty() ? "/" : path);

            if (uri.getRawQuery() != null) {
                normalized.append('?').append(uri.getRawQuery());
            }

            if (uri.getRawFragment() != null) {
                normalized.append('#').append(uri.getRawFragment());
            }

            return normalized.toString();
        } catch (URISyntaxException exception) {
            return trimmed;
        }
    }

    public record CreateResult(UrlResponse response, boolean created) {
    }
}
