package com.example.springdoc.dto;

import com.example.springdoc.model.CrawlJobStatus;
import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
public class CrawlJobStartResponse {

    private UUID jobId;
    private CrawlJobStatus status;
}
