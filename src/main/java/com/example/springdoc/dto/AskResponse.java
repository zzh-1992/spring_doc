package com.example.springdoc.dto;

import com.example.springdoc.model.AnswerMode;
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
    private AnswerMode mode;
    private List<ToolInvocation> toolCalls;
    private StructuredPayload structured;

    @Getter
    @Builder
    public static class Citation {
        private String source;
        private String excerpt;
    }

    @Getter
    @Builder
    public static class ToolInvocation {
        private String name;
        private String arguments;
    }

    @Getter
    @Builder
    public static class StructuredPayload {
        private String type;
        private Object data;
    }
}
