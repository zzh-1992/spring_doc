package com.example.springdoc.service;

import com.example.springdoc.dto.CrawlRequest;
import com.example.springdoc.dto.CrawlResponse;
import com.example.springdoc.model.CrawlJobStatus;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class AsyncCrawlExecutor {

    private final SiteCrawlService siteCrawlService;

    public AsyncCrawlExecutor(SiteCrawlService siteCrawlService) {
        this.siteCrawlService = siteCrawlService;
    }

    @Async("crawlTaskExecutor")
    public void run(UUID jobId, CrawlRequest request, CrawlProgress progress) {
        try {
            progress.setStatus(CrawlJobStatus.RUNNING);
            CrawlResponse result = siteCrawlService.crawl(
                    request.getSeedUrl(),
                    request.getPathPrefix(),
                    request.getMaxPages(),
                    request.getTopicId(),
                    request.getSkipExisting(),
                    progress
            );
            progress.setResult(result);
            progress.setStatus(CrawlJobStatus.COMPLETED);
        } catch (RuntimeException ex) {
            progress.setStatus(CrawlJobStatus.FAILED);
            progress.setErrorMessage(ex.getMessage());
        }
    }
}
