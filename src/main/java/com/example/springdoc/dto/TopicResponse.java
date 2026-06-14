package com.example.springdoc.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class TopicResponse {

    private UUID id;
    private String name;
    private String description;
    private long documentCount;
    private Instant createdAt;
}
