package com.urlshortener.util;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class ShortUrlParserTests {

    @Test
    void extractsBareCode() {
        assertThat(ShortUrlParser.extractCode("7k2m9x")).contains("7k2m9x");
    }

    @Test
    void extractsCodeFromShortPath() {
        assertThat(ShortUrlParser.extractCode("/r/7k2m9x")).contains("7k2m9x");
        assertThat(ShortUrlParser.extractCode("/r/7k2m9x/")).contains("7k2m9x");
        assertThat(ShortUrlParser.extractCode("/r/7k2m9x?utm=chat")).contains("7k2m9x");
    }

    @Test
    void extractsCodeFromFullShortUrl() {
        assertThat(ShortUrlParser.extractCode("http://localhost:5173/r/7k2m9x"))
                .contains("7k2m9x");
        assertThat(ShortUrlParser.extractCode("https://sho.rt/r/7k2m9x#top"))
                .contains("7k2m9x");
    }

    @Test
    void extractsCodeFromApiPaths() {
        assertThat(ShortUrlParser.extractCode("http://localhost:8080/api/urls/r/7k2m9x"))
                .contains("7k2m9x");
        assertThat(ShortUrlParser.extractCode("http://localhost:8080/api/urls/7k2m9x"))
                .contains("7k2m9x");
    }

    @Test
    void matchesAnyPathThatContainsTheShortLinkShape() {
        assertThat(ShortUrlParser.extractCode("https://example.com/r/page"))
                .contains("page");
    }

    @Test
    void rejectsValuesThatAreNotShortLinks() {
        assertThat(ShortUrlParser.extractCode("")).isEqualTo(Optional.empty());
        assertThat(ShortUrlParser.extractCode(null)).isEqualTo(Optional.empty());
        assertThat(ShortUrlParser.extractCode("not a short code!"))
                .isEqualTo(Optional.empty());
        assertThat(ShortUrlParser.extractCode("https://example.com/article"))
                .isEqualTo(Optional.empty());
    }
}
