package com.example.springdoc.service;

import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;

import java.util.UUID;

public final class VectorFilterUtil {

    private VectorFilterUtil() {
    }

    public static Filter.Expression build(UUID topicId, UUID documentId) {
        FilterExpressionBuilder builder = new FilterExpressionBuilder();

        if (topicId != null && documentId != null) {
            return builder.and(
                    builder.eq("topic_id", topicId.toString()),
                    builder.eq("document_id", documentId.toString())
            ).build();
        }
        if (topicId != null) {
            return builder.eq("topic_id", topicId.toString()).build();
        }
        if (documentId != null) {
            return builder.eq("document_id", documentId.toString()).build();
        }
        return null;
    }
}
