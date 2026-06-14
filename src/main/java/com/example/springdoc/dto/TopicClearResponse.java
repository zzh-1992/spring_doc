package com.example.springdoc.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
public class TopicClearResponse {

    private UUID topicId;
    private String topicName;
    private int deletedCount;
}
