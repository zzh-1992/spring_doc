package com.example.springdoc.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class ChatSessionResponse {

    private UUID id;
    private String title;
    private Instant createdAt;
}
