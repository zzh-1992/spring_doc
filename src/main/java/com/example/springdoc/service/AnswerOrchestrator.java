package com.example.springdoc.service;

import com.example.springdoc.config.AppProperties;
import com.example.springdoc.dto.AskResponse;
import com.example.springdoc.entity.TopicEntity;
import com.example.springdoc.model.AnswerMode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class AnswerOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(AnswerOrchestrator.class);

    private static final String RAG_SYSTEM_PROMPT = """
            You are a documentation assistant. Answer using only the context excerpts provided in the user message.
            Reply in the same language as the user's question.
            When the excerpts contain relevant information, answer clearly and concisely using that material.
            When the excerpts do not contain enough information, explain that the indexed documents do not cover \
            this point — never reply with vague refusals such as "You don't know."
            Do not invent facts beyond the excerpts.
            """;

    private static final String HYBRID_SYSTEM_PROMPT = """
            You are a documentation and RBAC assistant.
            Reply in the same language as the user's question.
            Use document excerpts for concepts, definitions, workflows, and policy explanations.
            Use available MCP tools for live RBAC data such as personas, users, persona owners, and buckets.
            For list or lookup questions, call the appropriate tool instead of guessing.
            When combining docs and tool results, explain clearly and summarize lists with markdown tables when helpful.
            If neither docs nor tools contain enough information, say so explicitly.
            """;

    private final ChatClient chatClient;
    private final RagService ragService;
    private final TopicService topicService;
    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;
    private final ObjectProvider<ToolCallbackProvider> mcpToolCallbackProvider;

    public AnswerOrchestrator(ChatClient chatClient,
                              RagService ragService,
                              TopicService topicService,
                              AppProperties appProperties,
                              ObjectMapper objectMapper,
                              ObjectProvider<ToolCallbackProvider> mcpToolCallbackProvider) {
        this.chatClient = chatClient;
        this.ragService = ragService;
        this.topicService = topicService;
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
        this.mcpToolCallbackProvider = mcpToolCallbackProvider;
    }

    public AskResponse ask(String question, UUID topicId, UUID documentId) {
        List<Document> retrieved = ragService.retrieveDocuments(question, topicId, documentId);
        List<AskResponse.Citation> citations = ragService.buildCitations(retrieved);
        String topicName = resolveTopicName(topicId);
        boolean toolsEnabled = isToolsEnabled(topicName);

        ToolInvocationRecorder recorder = new ToolInvocationRecorder();
        String systemPrompt = toolsEnabled ? HYBRID_SYSTEM_PROMPT : RAG_SYSTEM_PROMPT;
        String userMessage = buildUserMessage(question, retrieved, topicName, toolsEnabled);

        String answer;
        try {
            var prompt = chatClient.prompt()
                    .system(systemPrompt)
                    .user(userMessage);

            if (toolsEnabled) {
                ToolCallbackProvider provider = mcpToolCallbackProvider.getIfAvailable();
                if (provider != null) {
                    prompt = prompt.toolCallbacks(recorder.wrap(provider));
                } else {
                    log.warn("MCP tools enabled for topic {} but no ToolCallbackProvider bean is available", topicName);
                    toolsEnabled = false;
                }
            }

            answer = prompt.call().content();
        } catch (Exception ex) {
            log.warn("Hybrid answer failed, falling back to RAG-only response: {}", ex.getMessage());
            answer = chatClient.prompt()
                    .system(RAG_SYSTEM_PROMPT)
                    .user(buildUserMessage(question, retrieved, topicName, false))
                    .call()
                    .content();
            return AskResponse.builder()
                    .answer(answer)
                    .citations(citations)
                    .mode(AnswerMode.RAG)
                    .toolCalls(List.of())
                    .structured(null)
                    .build();
        }

        List<AskResponse.ToolInvocation> toolCalls = recorder.invocations();
        AskResponse.StructuredPayload structured = ToolInvocationRecorder.buildStructuredPayload(
                recorder.results(),
                objectMapper
        );
        AnswerMode mode = resolveMode(toolCalls, retrieved, toolsEnabled);

        return AskResponse.builder()
                .answer(answer)
                .citations(citations)
                .mode(mode)
                .toolCalls(toolCalls != null ? toolCalls : List.of())
                .structured(structured)
                .build();
    }

    private boolean isToolsEnabled(String topicName) {
        if (!appProperties.getMcp().isEnabled()) {
            return false;
        }
        return appProperties.getMcp().getRbacTopicName().equalsIgnoreCase(topicName);
    }

    private String resolveTopicName(UUID topicId) {
        if (topicId == null) {
            return TopicService.DEFAULT_SPRING_TOPIC;
        }
        TopicEntity topic = topicService.getTopic(topicId);
        return topic.getName();
    }

    private AnswerMode resolveMode(
            List<AskResponse.ToolInvocation> toolCalls,
            List<Document> retrieved,
            boolean toolsEnabled) {
        if (!toolsEnabled || toolCalls.isEmpty()) {
            return AnswerMode.RAG;
        }
        if (retrieved.isEmpty()) {
            return AnswerMode.TOOL;
        }
        return AnswerMode.HYBRID;
    }

    private String buildUserMessage(
            String question,
            List<Document> retrieved,
            String topicName,
            boolean toolsEnabled) {
        StringBuilder message = new StringBuilder();
        message.append("Current topic: ").append(topicName).append('\n');
        if (toolsEnabled) {
            message.append("""
                    MCP tools are available for live RBAC queries (personas, users, buckets).
                    Use tools for factual lookups and lists; use excerpts for conceptual answers.
                    """);
        }
        message.append("\nContext excerpts:\n");
        message.append(ragService.formatContext(retrieved));
        message.append("\n\nQuestion: ").append(question);
        return message.toString();
    }
}
