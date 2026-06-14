package com.example.springdoc.service;

import com.example.springdoc.model.CrawlActivityType;
import com.example.springdoc.model.CrawlJobStatus;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CrawlProgressTest {

    @Test
    void percentIsZeroWhenQueued() {
        CrawlProgress progress = new CrawlProgress(UUID.randomUUID(), "https://example.com", 100);
        assertEquals(0, progress.getPercent());
    }

    @Test
    void percentUsesProcessedOverTargetWhileRunning() {
        CrawlProgress progress = new CrawlProgress(UUID.randomUUID(), "https://example.com", 100);
        progress.setStatus(CrawlJobStatus.RUNNING);
        progress.updateDiscoveredCount(50);
        progress.recordImported("https://example.com/a.html", "A");
        progress.recordImported("https://example.com/b.html", "B");
        assertEquals(4, progress.getPercent());
    }

    @Test
    void percentIsHundredWhenCompleted() {
        CrawlProgress progress = new CrawlProgress(UUID.randomUUID(), "https://example.com", 100);
        progress.setStatus(CrawlJobStatus.COMPLETED);
        assertEquals(100, progress.getPercent());
    }

    @Test
    void percentShowsSmallValueDuringSitemapDiscovery() {
        CrawlProgress progress = new CrawlProgress(UUID.randomUUID(), "https://example.com", 100);
        progress.setStatus(CrawlJobStatus.RUNNING);
        progress.beginSitemapDiscovery();
        progress.updateDiscoveredCount(20);
        assertEquals(3, progress.getPercent());
    }

    @Test
    void processedCountIncludesImportedSkippedAndFailed() {
        CrawlProgress progress = new CrawlProgress(UUID.randomUUID(), "https://example.com", 100);
        progress.recordImported("https://example.com/a.html", "A");
        progress.recordSkipped("https://example.com/b.html");
        progress.recordFailed("https://example.com/c.html", "error");
        assertEquals(3, progress.getProcessedCount());
        assertEquals(1, progress.getImportedCount());
        assertEquals(1, progress.getSkippedCount());
        assertEquals(1, progress.getFailedCount());
        assertEquals(CrawlActivityType.FAILED, progress.getCurrentAction());
    }
}
