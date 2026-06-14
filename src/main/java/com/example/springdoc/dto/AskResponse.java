package com.example.springdoc.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;
import java.util.UUID;

@Getter
@Builder
public class AskResponse {

    private UUID sessionId;
    private String answer;
    private List<Citation> citations;

    @Getter
    @Builder
    public static class Citation {
        private String source;
        private String excerpt;
    }
}
