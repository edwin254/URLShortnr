package com.urlshortener.web;

import com.jayway.jsonpath.JsonPath;
import com.urlshortener.entity.Url;
import com.urlshortener.repository.UrlRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.rate-limit.requests-per-minute=10000")
@AutoConfigureMockMvc
@Transactional
class UrlApiValidationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UrlRepository urlRepository;

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "   ",
            "example.com/path",
            "http://",
            "http://?q=1",
            "http://example.com\\@evil.com",
            "http://[::1",
            "javascript:alert(1)",
            "data:text/html,<script>alert(1)</script>",
            "file:///C:/Windows/win.ini",
            "ftp://example.com/file"
    })
    void rejectsInvalidUrlsWithBadRequest(String url) throws Exception {
        mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(url)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void rejectsAUrlThatWouldExceedTheStoredLengthAfterNormalization() throws Exception {
        String url = "https://" + "a".repeat(2040);

        mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(url)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void acceptsAnUppercaseSchemeAndNormalizesIt() throws Exception {
        String suffix = "Path-" + UUID.randomUUID();
        String url = "HTTPS://EXAMPLE.COM/" + suffix;

        mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(url)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.longUrl").value("https://example.com/" + suffix));
    }

    @Test
    void acceptsAValidUrlAndReturnsCreated() throws Exception {
        String url = "https://example.com/valid-" + UUID.randomUUID();

        mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(url)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.shortUrl").isNotEmpty())
                .andExpect(jsonPath("$.noOfClicks").value(0))
                .andExpect(jsonPath("$.expired").value(false));
    }

    @Test
    void returnsOkAndTheExistingLinkForADuplicateActiveUrl() throws Exception {
        String url = "https://example.com/duplicate-" + UUID.randomUUID();

        MvcResult first = mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(url)))
                .andExpect(status().isCreated())
                .andReturn();

        String shortUrl = JsonPath.read(first.getResponse().getContentAsString(), "$.shortUrl");

        mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(url)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shortUrl").value(shortUrl));
    }

    @Test
    void createsANewLinkWhenTheMatchingDuplicateHasExpired() throws Exception {
        String url = "https://example.com/expired-duplicate-" + UUID.randomUUID();
        Url expired = urlRepository.save(Url.builder()
                .longUrl(url)
                .shortUrl("old" + UUID.randomUUID().toString().substring(0, 6))
                .noOfClicks(0L)
                .expirationTime(Instant.now().minusSeconds(3600))
                .build());

        MvcResult result = mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(url)))
                .andExpect(status().isCreated())
                .andReturn();

        String shortUrl = JsonPath.read(result.getResponse().getContentAsString(), "$.shortUrl");
        assertThat(shortUrl).isNotEqualTo(expired.getShortUrl());
    }

    @Test
    void rejectsATakenCustomShortCodeWithConflict() throws Exception {
        mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"longUrl":"https://example.com/first-%s","customShortCode":"fixed-code"}
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"longUrl":"https://example.com/second-%s","customShortCode":"fixed-code"}
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void returnsNotFoundForUnknownShortCodes() throws Exception {
        String code = "missing" + UUID.randomUUID().toString().substring(0, 6);

        mockMvc.perform(get("/api/urls/" + code))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(get("/api/urls/stats").param("shortUrl", code))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/r/" + code))
                .andExpect(status().isNotFound());
    }

    @Test
    void returnsGoneForAnExpiredShortLink() throws Exception {
        String code = "gone" + UUID.randomUUID().toString().substring(0, 6);
        urlRepository.save(Url.builder()
                .longUrl("https://example.com/expired-" + UUID.randomUUID())
                .shortUrl(code)
                .noOfClicks(0L)
                .expirationTime(Instant.now().minusSeconds(60))
                .build());

        mockMvc.perform(get("/r/" + code))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.status").value(410));
    }

    @Test
    void rejectsAnInvalidStatsLookupWithBadRequest() throws Exception {
        mockMvc.perform(get("/api/urls/stats").param("shortUrl", "not a short code!"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/urls/stats"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsAnUnreadableJsonBodyWithBadRequest() throws Exception {
        mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void incrementsClicksWhenTheShortLinkIsVisited() throws Exception {
        String url = "https://example.com/click-" + UUID.randomUUID();

        MvcResult created = mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(url)))
                .andExpect(status().isCreated())
                .andReturn();

        String code = JsonPath.read(created.getResponse().getContentAsString(), "$.shortUrl");

        mockMvc.perform(get("/r/" + code))
                .andExpect(status().isFound())
                .andExpect(result -> assertThat(result.getResponse().getRedirectedUrl()).isEqualTo(url));

        mockMvc.perform(get("/api/urls/stats").param("shortUrl", code))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clicks").value(1));
    }

    private String body(String url) {
        return "{\"longUrl\":\"" + escape(url) + "\"}";
    }

    private String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
