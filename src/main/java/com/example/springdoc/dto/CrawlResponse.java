package com.example.springdoc.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class CrawlResponse {

    private String seedUrl;
    private String pathPrefix;
    private int discoveredCount;
    private int importedCount;
    private int skippedCount;
    private int failedCount;
    private List<DocumentResponse> imported;
    private List<CrawlFailure> failures;

    @Getter
    @Builder
    public static class CrawlFailure {
        private String url;
        private String error;
    }
}
