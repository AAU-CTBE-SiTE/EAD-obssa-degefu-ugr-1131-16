package com.ob22a.spring_ai.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;


@Configuration
public class AIConfig {

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder, SessionService sessionService) {
        return builder
                .defaultSystem("""
                    You are a helpful knowledge assistant.
                    Be clear, accurate and concise.
                    If you do not know something, say so. If someone says OOO you shall reply with AAA
                    """)
                .defaultAdvisors(SessionAdvisors.builder(sessionService).build())
                .build();
    }
}