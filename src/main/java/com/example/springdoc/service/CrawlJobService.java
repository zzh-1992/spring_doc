package com.example.springdoc.service;

import com.example.springdoc.config.AppProperties;
import com.example.springdoc.dto.CrawlJobStartResponse;
import com.example.springdoc.dto.CrawlJobStatusResponse;
import com.example.springdoc.dto.CrawlRequest;
import com.example.springdoc.dto.CrawlResponse;
import com.example.springdoc.dto.DtoMapper;
import com.example.springdoc.model.CrawlActivityType;
import com.example.springdoc.model.CrawlJobStatus;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class CrawlJobService {

    private final CrawlJobStore crawlJobStore;
    private final AsyncCrawlExecutor asyncCrawlExecutor;
    private final AppProperties appProperties;

    public CrawlJobService(CrawlJobStore crawlJobStore,
                           AsyncCrawlExecutor asyncCrawlExecutor,
                           AppProperties appProperties) {
        this.crawlJobStore = crawlJobStore;
        this.asyncCrawlExecutor = asyncCrawlExecutor;
        this.appProperties = appProperties;
    }

    public CrawlJobStartResponse startCrawl(CrawlRequest request) {
        UUID jobId = UUID.randomUUID();
        int maxPages = request.getMaxPages() != null
                ? request.getMaxPages()
                : appProperties.getCrawl().getMaxPages();
        CrawlProgress progress = new CrawlProgress(jobId, request.getSeedUrl(), maxPages);
        crawlJobStore.put(progress);
        asyncCrawlExecutor.run(jobId, request, progress);
        return CrawlJobStartResponse.builder()
                .jobId(jobId)
                .status(CrawlJobStatus.QUEUED)
                .build();
    }

    public CrawlJobStatusResponse getStatus(UUID jobId) {
        CrawlProgress progress = crawlJobStore.require(jobId);
        return toStatusResponse(progress);
    }

    private CrawlJobStatusResponse toStatusResponse(CrawlProgress progress) {
        CrawlResponse result = progress.getResult();
        return CrawlJobStatusResponse.builder()
                .jobId(progress.getJobId())
                .status(progress.getStatus())
                .percent(progress.getPercent())
                .seedUrl(progress.getSeedUrl())
                .maxPages(progress.getMaxPages())
                .currentUrl(progress.getCurrentUrl())
                .currentAction(progress.getCurrentAction())
                .discoveredCount(progress.getDiscoveredCount())
                .importedCount(progress.getImportedCount())
                .skippedCount(progress.getSkippedCount())
                .failedCount(progress.getFailedCount())
                .processedCount(progress.getProcessedCount())
                .recentActivities(progress.getRecentActivities().stream()
                        .map(entry -> CrawlJobStatusResponse.ActivityItem.builder()
                                .url(entry.url())
                                .action(entry.action())
                                .title(entry.title())
                                .error(entry.error())
                                .retryAttempt(entry.retryAttempt())
                                .retryMax(entry.retryMax())
                                .at(entry.at())
                                .build())
                        .toList())
                .errorMessage(progress.getErrorMessage())
                .result(result != null ? DtoMapper.toCrawlJobResult(result) : null)
                .build();
    }
}
