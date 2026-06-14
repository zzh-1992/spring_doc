package com.example.springdoc.controller;

import com.example.springdoc.dto.AskRequest;
import com.example.springdoc.dto.AskResponse;
import com.example.springdoc.dto.ChatMessageResponse;
import com.example.springdoc.dto.ChatSessionResponse;
import com.example.springdoc.dto.DtoMapper;
import com.example.springdoc.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping("/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    public ChatSessionResponse createSession(@RequestBody(required = false) Map<String, String> body) {
        String title = body != null ? body.get("title") : null;
        return DtoMapper.toSessionResponse(chatService.createSession(title));
    }

    @GetMapping("/sessions/{sessionId}/messages")
    public List<ChatMessageResponse> listMessages(@PathVariable UUID sessionId) {
        return chatService.listMessages(sessionId).stream()
                .map(DtoMapper::toMessageResponse)
                .toList();
    }

    @PostMapping("/ask")
    public AskResponse ask(@Valid @RequestBody AskRequest request) {
        if (request.getSessionId() != null) {
            return chatService.askInSession(
                    request.getSessionId(),
                    request.getQuestion(),
                    request.getTopicId(),
                    request.getDocumentId()
            );
        }
        return chatService.ask(request.getQuestion(), request.getTopicId(), request.getDocumentId());
    }
}
