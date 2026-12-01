package com.urlshortener.service;

import com.urlshortener.dto.ClickStatsResponse;
import com.urlshortener.dto.CreateUrlRequest;
import com.urlshortener.dto.UrlResponse;
import com.urlshortener.entity.Url;
import com.urlshortener.exception.ApiException;
import com.urlshortener.repository.UrlRepository;
import com.urlshortener.util.ShortUrlParser;
import com.urlshortener.util.UrlNormalizer;
import org.springframework.dao.DataIntegrityViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.URISyntaxException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class UrlService {

    private static final char[] ALPHABET =
            "23456789abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ".toCharArray();
    private static final int CODE_LENGTH = 7;
    private static final int MAX_GENERATION_ATTEMPTS = 10;

    private static final Pattern SHORT_LINK_PATH = Pattern.compile(
            "^/(?:api/urls/)?r/([A-Za-z0-9-]{1,20})/?$"
    );
    private static final Pattern API_SHORT_LINK_PATH = Pattern.compile(
            "^/api/urls/([A-Za-z0-9-]{1,20})/?$"
    );

    private static final Logger log = LoggerFactory.getLogger(UrlService.class);

    private final UrlRepository urlRepository;
    private final SecureRandom random = new SecureRandom();

    public UrlService(UrlRepository urlRepository) {
        this.urlRepository = urlRepository;
    }

    @Transactional
    public CreateResult createShortUrl(CreateUrlRequest request) {
        String longUrl = normalize(request.longUrl());
        Instant expirationTime = request.expirationTime();

        if (expirationTime != null && !expirationTime.isAfter(Instant.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Expiration must be in the future.");
        }

        if (isExistingShortLink(longUrl)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "That URL is already a short link. Paste the original destination instead."
            );
        }

        Optional<Url> existing = findActiveLink(longUrl, expirationTime);
        if (existing.isPresent()) {
            log.info("Reused existing short link code={}", existing.get().getShortUrl());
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
            log.info("Created short link id={} code={} expiresAt={}",
                    saved.getId(), saved.getShortUrl(), saved.getExpirationTime());
            return new CreateResult(toResponse(saved), true);
        } catch (DataIntegrityViolationException exception) {
            Optional<Url> duplicate = findActiveLink(longUrl, expirationTime);
            if (duplicate.isPresent()) {
                return new CreateResult(toResponse(duplicate.get()), false);
            }

            if (requestedCode.isEmpty()) {
                throw new ApiException(
                        HttpStatus.CONFLICT,
                        "Could not allocate a unique short code. Please try again."
                );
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
        // Read the destination first, then increment with an expiry predicate.
        // The database update is the final authority if the link expires between
        // the read and the increment.
        Url url = findByShortUrl(shortUrl);
        Instant now = Instant.now();

        int updated = urlRepository.incrementClicks(url.getShortUrl(), now);
        if (updated == 0) {
            throw new ApiException(HttpStatus.GONE, "This short link has expired.");
        }

        log.debug("Tracked redirect code={} clickCountUpdated=true", url.getShortUrl());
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

    private Optional<Url> findActiveLink(String longUrl, Instant expirationTime) {
        return urlRepository
                .findActiveByLongUrl(
                        longUrl,
                        expirationTime,
                        Instant.now(),
                        PageRequest.of(0, 1)
                )
                .stream()
                .findFirst();
    }

    private Url findByShortUrl(String shortUrl) {
        return urlRepository.findByShortUrl(shortUrl)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "No short link matches that code."
                ));
    }

    private boolean isExpired(Url url) {
        // Expiration is exclusive: a link is expired at the exact expiry instant.
        return url.getExpirationTime() != null
                && !url.getExpirationTime().isAfter(Instant.now());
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

    private String normalize(String value) {
        try {
            return UrlNormalizer.normalize(value);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    private boolean isExistingShortLink(String longUrl) {
        try {
            URI uri = new URI(longUrl);
            String path = uri.getPath();

            if (path == null || path.isEmpty()) {
                return false;
            }

            Matcher matcher = SHORT_LINK_PATH.matcher(path);
            if (!matcher.matches()) {
                matcher = API_SHORT_LINK_PATH.matcher(path);
                if (!matcher.matches()) {
                    return false;
                }
            }

            String code = matcher.group(1);
            return !code.equals(longUrl) && urlRepository.existsByShortUrl(code);
        } catch (URISyntaxException exception) {
            return false;
        }
    }

    public record CreateResult(UrlResponse response, boolean created) {
    }
}
