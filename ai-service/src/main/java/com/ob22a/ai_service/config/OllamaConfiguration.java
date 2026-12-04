package com.ob22a.ai_service.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.boot.restclient.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

import java.time.Duration;

/**
 * Builds a ChatClient bean on top of the auto-configured Ollama chat model.
 * Prompt construction stays in AiAnswerService; this class only wires the client.
 */
@Configuration
public class OllamaConfiguration {

    @Bean
    public RestClientCustomizer ollamaClientTimeouts() {
        return builder -> {
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(Duration.ofSeconds(3));
            factory.setReadTimeout(Duration.ofSeconds(120));
            builder.requestFactory(factory);
        };
    }

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder) {
        return builder.build();
    }
}
