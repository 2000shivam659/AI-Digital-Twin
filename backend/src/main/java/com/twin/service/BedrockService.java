package com.twin.service;

import com.twin.model.ChatModels.ChatMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.BedrockRuntimeException;
import software.amazon.awssdk.services.bedrockruntime.model.ContentBlock;
import software.amazon.awssdk.services.bedrockruntime.model.ConversationRole;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseRequest;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseResponse;
import software.amazon.awssdk.services.bedrockruntime.model.InferenceConfiguration;
import software.amazon.awssdk.services.bedrockruntime.model.Message;

import java.util.ArrayList;
import java.util.List;

@Service
public class BedrockService {

    private static final int MAX_HISTORY_MESSAGES = 50;

    private final BedrockRuntimeClient bedrockClient;
    private final PromptContextService promptContextService;
    private final String modelId;

    public BedrockService(
            BedrockRuntimeClient bedrockClient,
            PromptContextService promptContextService,
            @Value("${app.bedrock-model-id:amazon.nova-micro-v1:0}") String modelId
    ) {
        this.bedrockClient = bedrockClient;
        this.promptContextService = promptContextService;
        this.modelId = modelId;
    }

    public String getModelId() {
        return modelId;
    }

    public String generateReply(List<ChatMessage> conversation, String userMessage) {
        List<Message> messages = new ArrayList<>();

        messages.add(Message.builder()
                .role(ConversationRole.USER)
                .content(ContentBlock.fromText("System: " + promptContextService.getSystemPrompt()))
                .build());

        int startIdx = Math.max(0, conversation.size() - MAX_HISTORY_MESSAGES);
        for (int i = startIdx; i < conversation.size(); i++) {
            ChatMessage msg = conversation.get(i);
            ConversationRole role = "assistant".equalsIgnoreCase(msg.role())
                    ? ConversationRole.ASSISTANT
                    : ConversationRole.USER;
            messages.add(Message.builder()
                    .role(role)
                    .content(ContentBlock.fromText(msg.content()))
                    .build());
        }

        messages.add(Message.builder()
                .role(ConversationRole.USER)
                .content(ContentBlock.fromText(userMessage))
                .build());

        try {
            ConverseResponse response = bedrockClient.converse(ConverseRequest.builder()
                    .modelId(modelId)
                    .messages(messages)
                    .inferenceConfig(InferenceConfiguration.builder()
                            .maxTokens(2000)
                            .temperature(0.7f)
                            .topP(0.9f)
                            .build())
                    .build());

            return response.output().message().content().getFirst().text();
        } catch (BedrockRuntimeException e) {
            String code = e.awsErrorDetails() != null ? e.awsErrorDetails().errorCode() : "";
            if ("ValidationException".equals(code)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid message format for Bedrock", e);
            }
            if ("AccessDeniedException".equals(code)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied to Bedrock model", e);
            }
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Bedrock error: " + e.getMessage(), e);
        }
    }
}
