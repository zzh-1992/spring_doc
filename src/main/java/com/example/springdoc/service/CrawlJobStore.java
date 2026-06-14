package com.example.springdoc.service;

import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class CrawlJobStore {

    private final ConcurrentHashMap<UUID, CrawlProgress> jobs = new ConcurrentHashMap<>();

    public void put(CrawlProgress progress) {
        jobs.put(progress.getJobId(), progress);
    }

    public Optional<CrawlProgress> find(UUID jobId) {
        return Optional.ofNullable(jobs.get(jobId));
    }

    public CrawlProgress require(UUID jobId) {
        return find(jobId).orElseThrow(() -> new IllegalArgumentException("Crawl job not found: " + jobId));
    }
}
