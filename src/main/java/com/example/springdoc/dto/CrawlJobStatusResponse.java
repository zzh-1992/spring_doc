package com.example.springdoc.dto;

import com.example.springdoc.model.CrawlActivityType;
import com.example.springdoc.model.CrawlJobStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Getter
@Builder
public class CrawlJobStatusResponse {

    private UUID jobId;
    private CrawlJobStatus status;
    private int percent;
    private String seedUrl;
    private int maxPages;
    private String currentUrl;
    private CrawlActivityType currentAction;
    private int discoveredCount;
    private int importedCount;
    private int skippedCount;
    private int failedCount;
    private int processedCount;
    private List<ActivityItem> recentActivities;
    private String errorMessage;
    private CrawlJobResult result;

    @Getter
    @Builder
    public static class ActivityItem {
        private String url;
        private CrawlActivityType action;
        private String title;
        private String error;
        private Integer retryAttempt;
        private Integer retryMax;
        private Instant at;
    }
}
