package com.example.springdoc.service;

import com.example.springdoc.dto.AskResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;

import java.util.ArrayList;
import java.util.List;

public final class ToolInvocationRecorder {

    private static final Logger log = LoggerFactory.getLogger(ToolInvocationRecorder.class);

    private final List<AskResponse.ToolInvocation> invocations = new ArrayList<>();
    private final List<RecordedToolResult> results = new ArrayList<>();

    public List<AskResponse.ToolInvocation> invocations() {
        return List.copyOf(invocations);
    }

    public List<RecordedToolResult> results() {
        return List.copyOf(results);
    }

    public ToolCallbackProvider wrap(ToolCallbackProvider delegate) {
        ToolCallback[] wrapped = java.util.Arrays.stream(delegate.getToolCallbacks())
                .map(this::wrap)
                .toArray(ToolCallback[]::new);
        return () -> wrapped;
    }

    private ToolCallback wrap(ToolCallback callback) {
        return new ToolCallback() {
            @Override
            public org.springframework.ai.tool.definition.ToolDefinition getToolDefinition() {
                return callback.getToolDefinition();
            }

            @Override
            public String call(String toolInput) {
                String toolName = callback.getToolDefinition().name();
                log.info("MCP client tool invoke [{}] arguments: {}", toolName, toolInput);
                invocations.add(AskResponse.ToolInvocation.builder()
                        .name(toolName)
                        .arguments(toolInput)
                        .build());
                String result = callback.call(toolInput);
                results.add(new RecordedToolResult(toolName, result));
                log.info("MCP client tool complete [{}] resultLength={}", toolName, result != null ? result.length() : 0);
                return result;
            }
        };
    }

    public record RecordedToolResult(String name, String result) {
    }

    public static AskResponse.StructuredPayload buildStructuredPayload(
            List<RecordedToolResult> results,
            ObjectMapper objectMapper) {
        for (int index = results.size() - 1; index >= 0; index--) {
            RecordedToolResult recorded = results.get(index);
            String type = structuredTypeFor(recorded.name());
            if (type == null) {
                continue;
            }
            try {
                Object data = objectMapper.readValue(recorded.result(), Object.class);
                return AskResponse.StructuredPayload.builder()
                        .type(type)
                        .data(data)
                        .build();
            } catch (JsonProcessingException ignored) {
                // fall through to next result
            }
        }
        return null;
    }

    private static String structuredTypeFor(String toolName) {
        return switch (toolName) {
            case "listPersonas" -> "persona_list";
            case "listPersonOwners", "getUsersByPersona" -> "user_list";
            case "listBuckets" -> "bucket_list";
            case "getPersona" -> "persona_detail";
            case "getPersonOwner" -> "user_detail";
            case "getBucket" -> "bucket_detail";
            case "getPersonaOwner" -> "persona_owner";
            default -> null;
        };
    }
}
