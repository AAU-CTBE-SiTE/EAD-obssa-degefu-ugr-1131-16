package com.ob22a.spring_ai.controller;

import com.ob22a.spring_ai.dto.Quiz;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/quiz")
public class QuizController {

    private final ChatClient chatClient;

    public QuizController(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    @GetMapping
    public Quiz generate(@RequestParam String topic) {
        return chatClient.prompt()
                .user( u -> u .text("""
                    Generate three multiple-choice questions
                    about {topic}.
                    Each question must have four options.
                    """).param("topic",topic)
                )
                .call()
                .entity(Quiz.class);
    }
}