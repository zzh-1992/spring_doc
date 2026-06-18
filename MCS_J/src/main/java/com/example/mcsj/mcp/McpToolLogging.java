package com.example.mcsj.mcp;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class McpToolLogging {

    private static final Logger log = LoggerFactory.getLogger(McpToolLogging.class);

    private McpToolLogging() {
    }

    static void invoke(String toolName, Object... keyValues) {
        log.info("MCP tool invoke [{}] params: {}", toolName, formatParams(keyValues));
    }

    static void complete(String toolName, String... details) {
        log.info("MCP tool complete [{}] result: {}", toolName, String.join(", ", details));
    }

    static IllegalArgumentException notFound(String toolName, String message) {
        log.warn("MCP tool failed [{}] error: {}", toolName, message);
        return new IllegalArgumentException(message);
    }

    private static String formatParams(Object... keyValues) {
        if (keyValues.length == 0) {
            return "{}";
        }
        StringBuilder builder = new StringBuilder("{");
        for (int index = 0; index < keyValues.length; index += 2) {
            if (index > 0) {
                builder.append(", ");
            }
            String key = String.valueOf(keyValues[index]);
            Object value = index + 1 < keyValues.length ? keyValues[index + 1] : null;
            builder.append(key).append('=').append(value == null ? "null" : value);
        }
        builder.append('}');
        return builder.toString();
    }
}
