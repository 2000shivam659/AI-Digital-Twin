package com.twin.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.twin.model.ChatModels.ChatMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Service
public class MemoryService {

    private static final TypeReference<List<ChatMessage>> MESSAGE_LIST_TYPE = new TypeReference<>() {};

    private final S3Client s3Client;
    private final ObjectMapper objectMapper;
    private final boolean useS3;
    private final String s3Bucket;
    private final String memoryDir;

    public MemoryService(
            S3Client s3Client,
            ObjectMapper objectMapper,
            @Value("${app.use-s3:false}") boolean useS3,
            @Value("${app.s3-bucket:}") String s3Bucket,
            @Value("${app.memory-dir:../memory}") String memoryDir
    ) {
        this.s3Client = s3Client;
        this.objectMapper = objectMapper;
        this.useS3 = useS3;
        this.s3Bucket = s3Bucket;
        this.memoryDir = memoryDir;
    }

    public boolean isUseS3() {
        return useS3;
    }

    public List<ChatMessage> loadConversation(String sessionId) {
        String key = sessionId + ".json";
        if (useS3) {
            try {
                ResponseInputStream<GetObjectResponse> response = s3Client.getObject(
                        GetObjectRequest.builder().bucket(s3Bucket).key(key).build()
                );
                return new ArrayList<>(objectMapper.readValue(response, MESSAGE_LIST_TYPE));
            } catch (NoSuchKeyException e) {
                return new ArrayList<>();
            } catch (IOException e) {
                throw new IllegalStateException("Failed to read conversation from S3", e);
            }
        }

        Path filePath = Path.of(memoryDir, key);
        if (!Files.exists(filePath)) {
            return new ArrayList<>();
        }
        try {
            return new ArrayList<>(objectMapper.readValue(filePath.toFile(), MESSAGE_LIST_TYPE));
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read conversation from local disk", e);
        }
    }

    public void saveConversation(String sessionId, List<ChatMessage> messages) {
        String key = sessionId + ".json";
        try {
            String json = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(messages);
            if (useS3) {
                s3Client.putObject(
                        PutObjectRequest.builder()
                                .bucket(s3Bucket)
                                .key(key)
                                .contentType("application/json")
                                .build(),
                        RequestBody.fromString(json)
                );
                return;
            }

            Path dir = Path.of(memoryDir);
            Files.createDirectories(dir);
            Files.writeString(dir.resolve(key), json);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to persist conversation history", e);
        }
    }
}
