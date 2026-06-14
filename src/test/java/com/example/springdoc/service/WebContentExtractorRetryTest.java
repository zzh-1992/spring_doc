package com.example.springdoc.service;

import com.example.springdoc.model.CrawlActivityType;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WebContentExtractorRetryTest {

    private final WebContentExtractor extractor = new WebContentExtractor();

    @Test
    void retriesUpToThreeTimesBeforeFailing() {
        AtomicInteger retryNotifications = new AtomicInteger();

        HtmlFetchContext.runWith(
                (url, retryAttempt, maxRetries, error) -> retryNotifications.incrementAndGet(),
                () -> assertThrows(RuntimeException.class, () ->
                        extractor.extract(java.net.URI.create("https://invalid.invalid.test/page.html"))
                )
        );

        assertEquals(WebContentExtractor.MAX_RETRIES, retryNotifications.get());
    }

    @Test
    void recordsRetryActivityInCrawlProgress() {
        CrawlProgress progress = new CrawlProgress(UUID.randomUUID(), "https://example.com", 10);
        progress.recordRetry("https://example.com/a.html", 2, 3, "Failed to read HTML resource");

        assertEquals(CrawlActivityType.RETRYING, progress.getCurrentAction());
        assertEquals(1, progress.getRecentActivities().size());
        assertEquals(2, progress.getRecentActivities().get(0).retryAttempt());
        assertEquals(3, progress.getRecentActivities().get(0).retryMax());
    }
}
