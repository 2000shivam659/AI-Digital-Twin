package com.twin.service;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Service
public class PromptContextService {

    private final String systemPrompt;

    public PromptContextService() {
        this.systemPrompt = loadPrompt();
    }

    public String getSystemPrompt() {
        return systemPrompt;
    }

    private String loadPrompt() {
        try {
            ClassPathResource resource = new ClassPathResource("me.txt");
            return resource.getContentAsString(StandardCharsets.UTF_8).trim();
        } catch (IOException e) {
            return "You are a helpful AI Digital Twin representing Shivam Singh.";
        }
    }
}
