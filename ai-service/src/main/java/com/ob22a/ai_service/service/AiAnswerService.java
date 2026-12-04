package com.ob22a.ai_service.service;

import com.ob22a.ai_service.exception.OllamaUnavailableException;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Turns structured database facts into a short natural-language sentence via Ollama.
 * Factual numbers always come from the Map produced by OrderQueryService.
 */
@Service
public class AiAnswerService {

    private final ChatClient chatClient;

    public AiAnswerService(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    public String narrate(String question, Map<String, Object> facts) {
        String systemPrompt = """
                You are a careful assistant for an e-commerce lab.
                Use ONLY the provided JSON facts. Do not invent customers, products, quantities, or order counts.
                Answer in one or two clear sentences.
                If the facts indicate that something was not found, say so plainly.
                """;

        String userPrompt = """
                Question: %s

                Facts JSON:
                %s
                """.formatted(question, facts);

        try {
            return chatClient.prompt()
                    .system(systemPrompt)
                    .user(userPrompt)
                    .call()
                    .content();
        } catch (Exception ex) {
            throw new OllamaUnavailableException(
                    "Unable to reach Ollama or generate a response: " + ex.getMessage(),
                    ex
            );
        }
    }
}
