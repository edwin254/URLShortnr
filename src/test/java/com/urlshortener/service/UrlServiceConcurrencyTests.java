package com.urlshortener.service;

import com.urlshortener.dto.ClickStatsResponse;
import com.urlshortener.dto.CreateUrlRequest;
import com.urlshortener.repository.UrlRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class UrlServiceConcurrencyTests {

    @Autowired
    private UrlService urlService;

    @Autowired
    private UrlRepository urlRepository;

    @Test
    void countsEveryConcurrentClick() throws Exception {
        UrlService.CreateResult created = urlService.createShortUrl(
                new CreateUrlRequest(
                        "https://example.com/concurrent-" + UUID.randomUUID(),
                        null,
                        null
                )
        );

        String code = created.response().shortUrl();
        int visits = 40;

        CountDownLatch ready = new CountDownLatch(visits);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(8);
        List<Future<?>> futures = new ArrayList<>();

        try {
            for (int index = 0; index < visits; index++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    start.await(10, TimeUnit.SECONDS);
                    urlService.trackClick(code);
                    return null;
                }));
            }

            ready.await(10, TimeUnit.SECONDS);
            start.countDown();

            for (Future<?> future : futures) {
                future.get(30, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }

        ClickStatsResponse stats = urlService.getClickStats(code);
        assertThat(stats.clicks()).isEqualTo(visits);

        urlRepository.deleteById(created.response().id());
    }
}
