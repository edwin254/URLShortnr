package com.urlshortener.service;

import com.urlshortener.dto.CreateUrlRequest;
import com.urlshortener.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class UrlServiceTests {

    @Autowired
    private UrlService urlService;

    @Test
    void reusesTheExistingShortLinkForTheSameDestination() {
        UrlService.CreateResult first = urlService.createShortUrl(
                new CreateUrlRequest("https://example.com/duplicate", null, null)
        );

        UrlService.CreateResult second = urlService.createShortUrl(
                new CreateUrlRequest("https://EXAMPLE.com/duplicate", null, null)
        );

        assertThat(first.created()).isTrue();
        assertThat(second.created()).isFalse();
        assertThat(second.response().shortUrl()).isEqualTo(first.response().shortUrl());
        assertThat(second.response().noOfClicks()).isZero();
    }

    @Test
    void treatsAnEmptyPathAndRootSlashAsTheSameDestination() {
        UrlService.CreateResult first = urlService.createShortUrl(
                new CreateUrlRequest("https://example.com", null, null)
        );

        UrlService.CreateResult second = urlService.createShortUrl(
                new CreateUrlRequest("https://example.com/", null, null)
        );

        assertThat(second.created()).isFalse();
        assertThat(second.response().shortUrl()).isEqualTo(first.response().shortUrl());
    }

    @Test
    void rejectsAnExistingShortLinkAsTheDestination() {
        UrlService.CreateResult first = urlService.createShortUrl(
                new CreateUrlRequest("https://example.com/original", "original-link", null)
        );

        String shortLink = "http://localhost:8080/r/" + first.response().shortUrl();

        assertThatThrownBy(() -> urlService.createShortUrl(
                new CreateUrlRequest(shortLink, null, null)
        ))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("already a short link");
    }
}
