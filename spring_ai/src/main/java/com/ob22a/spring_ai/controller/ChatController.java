package com.ob22a.spring_ai.controller;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import org.springframework.http.MediaType;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatClient chatClient;

    public ChatController(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    @GetMapping(
            value = "/stream",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE
    )
    public Flux<String> stream(@RequestParam String message) {
        return chatClient.prompt()
                .user(message)
                .stream()
                .content();
    }

    @PostMapping
    public String chat(@RequestBody String message) {
        return chatClient.prompt()
                .user(message)
                .call()
                .content();
    }

    @GetMapping("/tutor")
    public String tutor(@RequestParam String topic) {
        return chatClient.prompt()
                .system("""
                You are a university computer science tutor.
                Explain concepts step by step.
                Include practical examples.
                End with three quiz questions.
                """)
                .user("Teach me about " + topic)
                .call()
                .content();
    }

    @PostMapping("/explain")
    public String explain(
            @RequestParam String topic,
            @RequestParam String level) {

        return chatClient.prompt()
                .system("You are a computer science tutor.")
                .user(u -> u.text("""
                    Explain {topic} at a {level} level.
                    Include an analogy and a code example.
                    """)
                        .param("topic", topic)
                        .param("level", level))
                .call()
                .content();
    }
}
