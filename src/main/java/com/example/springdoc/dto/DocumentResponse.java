package com.example.springdoc.dto;

import com.example.springdoc.model.DocumentSourceType;
import com.example.springdoc.model.DocumentStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class DocumentResponse {

    private UUID id;
    private UUID topicId;
    private String topicName;
    private String title;
    private DocumentSourceType sourceType;
    private String sourceUrl;
    private DocumentStatus status;
    private Integer chunkCount;
    private Instant lastFetchedAt;
    private Instant createdAt;
    private String errorMessage;
}
