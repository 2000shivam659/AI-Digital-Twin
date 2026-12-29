package com.twin.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

public final class ChatModels {

    private ChatModels() {
    }

    public record ChatRequest(
            @NotBlank(message = "message must not be blank") String message,
            @JsonProperty("session_id") String sessionId
    ) {
    }

    public record ChatResponse(
            String response,
            @JsonProperty("session_id") String sessionId
    ) {
    }

    public record ChatMessage(
            String role,
            String content,
            String timestamp
    ) {
    }

    public record ConversationResponse(
            @JsonProperty("session_id") String sessionId,
            List<ChatMessage> messages
    ) {
    }
}
