package com.example.springdoc.service;

import com.example.springdoc.dto.AskResponse;
import com.example.springdoc.entity.ChatMessage;
import com.example.springdoc.entity.ChatSession;
import com.example.springdoc.model.MessageRole;
import com.example.springdoc.repository.ChatMessageRepository;
import com.example.springdoc.repository.ChatSessionRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ChatService {

    private final ChatSessionRepository chatSessionRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final AnswerOrchestrator answerOrchestrator;
    private final TopicService topicService;
    private final ObjectMapper objectMapper;

    public ChatService(ChatSessionRepository chatSessionRepository,
                       ChatMessageRepository chatMessageRepository,
                       AnswerOrchestrator answerOrchestrator,
                       TopicService topicService,
                       ObjectMapper objectMapper) {
        this.chatSessionRepository = chatSessionRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.answerOrchestrator = answerOrchestrator;
        this.topicService = topicService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ChatSession createSession(String title) {
        ChatSession session = new ChatSession();
        session.setTitle(title != null && !title.isBlank() ? title : "New chat");
        return chatSessionRepository.save(session);
    }

    @Transactional(readOnly = true)
    public List<ChatMessage> listMessages(UUID sessionId) {
        return chatMessageRepository.findBySessionIdOrderByCreatedAtAsc(sessionId);
    }

    @Transactional
    public AskResponse askInSession(UUID sessionId, String question, UUID topicId, UUID documentId) {
        ChatSession session = chatSessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

        UUID resolvedTopicId = topicId != null ? topicService.resolveTopicId(topicId).getId() : null;

        saveMessage(session, MessageRole.USER, question, null);

        AskResponse response = answerOrchestrator.ask(question, resolvedTopicId, documentId);
        saveMessage(session, MessageRole.ASSISTANT, response.getAnswer(), serializeCitations(response));

        return AskResponse.builder()
                .sessionId(sessionId)
                .answer(response.getAnswer())
                .citations(response.getCitations())
                .mode(response.getMode())
                .toolCalls(response.getToolCalls())
                .structured(response.getStructured())
                .build();
    }

    @Transactional
    public AskResponse ask(String question, UUID topicId, UUID documentId) {
        UUID resolvedTopicId = topicId != null ? topicService.resolveTopicId(topicId).getId() : null;
        AskResponse response = answerOrchestrator.ask(question, resolvedTopicId, documentId);
        return AskResponse.builder()
                .answer(response.getAnswer())
                .citations(response.getCitations())
                .mode(response.getMode())
                .toolCalls(response.getToolCalls())
                .structured(response.getStructured())
                .build();
    }

    private void saveMessage(ChatSession session, MessageRole role, String content, String citations) {
        ChatMessage message = new ChatMessage();
        message.setSession(session);
        message.setRole(role);
        message.setContent(content);
        message.setCitations(citations);
        chatMessageRepository.save(message);
    }

    private String serializeCitations(AskResponse response) {
        if (response.getCitations() == null || response.getCitations().isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(response.getCitations());
        } catch (JsonProcessingException ex) {
            return null;
        }
    }
}
