package com.example.springdoc.dto;

import com.example.springdoc.entity.DocumentEntity;
import com.example.springdoc.entity.ChatMessage;
import com.example.springdoc.entity.ChatSession;
import com.example.springdoc.entity.TopicEntity;

public final class DtoMapper {

    private DtoMapper() {
    }

    public static DocumentResponse toDocumentResponse(DocumentEntity entity) {
        return toDocumentResponse(entity, null);
    }

    public static DocumentResponse toDocumentResponse(DocumentEntity entity, TopicEntity topic) {
        return DocumentResponse.builder()
                .id(entity.getId())
                .topicId(entity.getTopicId())
                .topicName(topic != null ? topic.getName() : null)
                .title(entity.getTitle())
                .sourceType(entity.getSourceType())
                .sourceUrl(entity.getSourceUrl())
                .status(entity.getStatus())
                .chunkCount(entity.getChunkCount())
                .lastFetchedAt(entity.getLastFetchedAt())
                .createdAt(entity.getCreatedAt())
                .errorMessage(entity.getErrorMessage())
                .build();
    }

    public static ChatSessionResponse toSessionResponse(ChatSession session) {
        return ChatSessionResponse.builder()
                .id(session.getId())
                .title(session.getTitle())
                .createdAt(session.getCreatedAt())
                .build();
    }

    public static ChatMessageResponse toMessageResponse(ChatMessage message) {
        return ChatMessageResponse.builder()
                .id(message.getId())
                .role(message.getRole())
                .content(message.getContent())
                .citations(message.getCitations())
                .createdAt(message.getCreatedAt())
                .build();
    }

    public static CrawlJobResult toCrawlJobResult(CrawlResponse response) {
        return CrawlJobResult.builder()
                .seedUrl(response.getSeedUrl())
                .pathPrefix(response.getPathPrefix())
                .discoveredCount(response.getDiscoveredCount())
                .importedCount(response.getImportedCount())
                .skippedCount(response.getSkippedCount())
                .failedCount(response.getFailedCount())
                .imported(response.getImported())
                .failures(response.getFailures())
                .build();
    }
}
