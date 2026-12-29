package com.twin.controller;

import com.twin.model.ChatModels.ChatMessage;
import com.twin.model.ChatModels.ChatRequest;
import com.twin.model.ChatModels.ChatResponse;
import com.twin.model.ChatModels.ConversationResponse;
import com.twin.service.BedrockService;
import com.twin.service.MemoryService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
public class ChatController {

    private final BedrockService bedrockService;
    private final MemoryService memoryService;

    public ChatController(BedrockService bedrockService, MemoryService memoryService) {
        this.bedrockService = bedrockService;
        this.memoryService = memoryService;
    }

    @GetMapping("/")
    public Map<String, Object> root() {
        return Map.of(
                "message", "AI Digital Twin API (Java 21 + Spring Boot + AWS Bedrock)",
                "memory_enabled", true,
                "storage", memoryService.isUseS3() ? "S3" : "local",
                "ai_model", bedrockService.getModelId()
        );
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "healthy",
                "use_s3", memoryService.isUseS3(),
                "bedrock_model", bedrockService.getModelId()
        );
    }

    @PostMapping("/chat")
    public ChatResponse chat(@Valid @RequestBody ChatRequest request) {
        String sessionId = (request.sessionId() != null && !request.sessionId().isBlank())
                ? request.sessionId()
                : UUID.randomUUID().toString();

        List<ChatMessage> conversation = memoryService.loadConversation(sessionId);
        String assistantResponse = bedrockService.generateReply(conversation, request.message());

        String now = Instant.now().toString();
        conversation.add(new ChatMessage("user", request.message(), now));
        conversation.add(new ChatMessage("assistant", assistantResponse, Instant.now().toString()));
        memoryService.saveConversation(sessionId, conversation);

        return new ChatResponse(assistantResponse, sessionId);
    }

    @GetMapping("/conversation/{sessionId}")
    public ConversationResponse getConversation(@PathVariable String sessionId) {
        return new ConversationResponse(sessionId, memoryService.loadConversation(sessionId));
    }
}
