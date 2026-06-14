package com.example.springdoc.dto;

import com.example.springdoc.model.MessageRole;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class ChatMessageResponse {

    private UUID id;
    private MessageRole role;
    private String content;
    private String citations;
    private Instant createdAt;
}
