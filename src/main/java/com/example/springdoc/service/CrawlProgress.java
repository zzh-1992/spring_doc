package com.example.springdoc.service;

import com.example.springdoc.dto.CrawlResponse;
import com.example.springdoc.model.CrawlActivityType;
import com.example.springdoc.model.CrawlJobStatus;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

public class CrawlProgress {

    private static final int MAX_RECENT_ACTIVITIES = 30;

    private final UUID jobId;
    private final String seedUrl;
    private final int maxPages;
    private volatile CrawlJobStatus status = CrawlJobStatus.QUEUED;
    private volatile String currentUrl;
    private volatile CrawlActivityType currentAction;
    private final AtomicInteger discoveredCount = new AtomicInteger();
    private final AtomicInteger importedCount = new AtomicInteger();
    private final AtomicInteger skippedCount = new AtomicInteger();
    private final AtomicInteger failedCount = new AtomicInteger();
    private volatile String errorMessage;
    private volatile CrawlResponse result;
    private final Deque<ActivityEntry> recentActivities = new ArrayDeque<>();

    public CrawlProgress(UUID jobId, String seedUrl, int maxPages) {
        this.jobId = jobId;
        this.seedUrl = seedUrl;
        this.maxPages = maxPages;
    }

    public UUID getJobId() {
        return jobId;
    }

    public String getSeedUrl() {
        return seedUrl;
    }

    public int getMaxPages() {
        return maxPages;
    }

    public CrawlJobStatus getStatus() {
        return status;
    }

    public void setStatus(CrawlJobStatus status) {
        this.status = status;
    }

    public String getCurrentUrl() {
        return currentUrl;
    }

    public CrawlActivityType getCurrentAction() {
        return currentAction;
    }

    public int getDiscoveredCount() {
        return discoveredCount.get();
    }

    public int getImportedCount() {
        return importedCount.get();
    }

    public int getSkippedCount() {
        return skippedCount.get();
    }

    public int getFailedCount() {
        return failedCount.get();
    }

    public int getProcessedCount() {
        return importedCount.get() + skippedCount.get() + failedCount.get();
    }

    public int getPercent() {
        if (status == CrawlJobStatus.COMPLETED) {
            return 100;
        }
        if (status == CrawlJobStatus.FAILED) {
            return Math.min(99, computeRunningPercent());
        }
        if (status != CrawlJobStatus.RUNNING) {
            return 0;
        }
        return computeRunningPercent();
    }

    private int computeRunningPercent() {
        int processed = getProcessedCount();
        int discovered = discoveredCount.get();
        if (processed == 0 && currentAction == CrawlActivityType.DISCOVERING_SITEMAP) {
            return Math.min(5, discovered > 0 ? 3 : 1);
        }
        int target = Math.max(1, Math.min(maxPages, discovered > 0 ? discovered : maxPages));
        return Math.min(99, processed * 100 / target);
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public CrawlResponse getResult() {
        return result;
    }

    public void setResult(CrawlResponse result) {
        this.result = result;
    }

    public synchronized List<ActivityEntry> getRecentActivities() {
        return new ArrayList<>(recentActivities);
    }

    public void beginSitemapDiscovery() {
        currentAction = CrawlActivityType.DISCOVERING_SITEMAP;
        currentUrl = null;
    }

    public void updateDiscoveredCount(int count) {
        discoveredCount.set(count);
    }

    public void beginImport(String url) {
        currentUrl = url;
        currentAction = CrawlActivityType.IMPORTING;
    }

    public void beginSkip(String url) {
        currentUrl = url;
        currentAction = CrawlActivityType.SKIPPING;
    }

    public void recordImported(String url, String title) {
        importedCount.incrementAndGet();
        addActivity(url, CrawlActivityType.IMPORTING, title, null, null, null);
        currentUrl = url;
        currentAction = CrawlActivityType.IMPORTING;
    }

    public void recordSkipped(String url) {
        skippedCount.incrementAndGet();
        addActivity(url, CrawlActivityType.SKIPPING, null, null, null, null);
        currentUrl = url;
        currentAction = CrawlActivityType.SKIPPING;
    }

    public void recordFailed(String url, String error) {
        failedCount.incrementAndGet();
        addActivity(url, CrawlActivityType.FAILED, null, error, null, null);
        currentUrl = url;
        currentAction = CrawlActivityType.FAILED;
    }

    public void recordRetry(String url, int retryAttempt, int maxRetries, String error) {
        addActivity(url, CrawlActivityType.RETRYING, null, error, retryAttempt, maxRetries);
        currentUrl = url;
        currentAction = CrawlActivityType.RETRYING;
    }

    private synchronized void addActivity(String url,
                                          CrawlActivityType type,
                                          String title,
                                          String error,
                                          Integer retryAttempt,
                                          Integer retryMax) {
        recentActivities.addFirst(new ActivityEntry(url, type, title, error, retryAttempt, retryMax, Instant.now()));
        while (recentActivities.size() > MAX_RECENT_ACTIVITIES) {
            recentActivities.removeLast();
        }
    }

    public record ActivityEntry(
            String url,
            CrawlActivityType action,
            String title,
            String error,
            Integer retryAttempt,
            Integer retryMax,
            Instant at
    ) {
    }
}
