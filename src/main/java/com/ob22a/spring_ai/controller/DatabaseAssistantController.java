package com.ob22a.spring_ai.controller;

import com.ob22a.spring_ai.tools.CourseTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/db-assistant")
public class DatabaseAssistantController {

    private final ChatClient chatClient;
    private final CourseTools courseTools;

    public DatabaseAssistantController(
            ChatClient chatClient,
            CourseTools courseTools) {

        this.chatClient = chatClient;
        this.courseTools = courseTools;
    }

    @PostMapping
    public String ask(@RequestParam String conversationId,@RequestParam String question) {

        return chatClient.prompt()
                .system("""
                    You are a university course assistant.

                    Use the available tools to retrieve
                    current course information.

                    Never invent database information.
                    If a course does not exist, say so.
                    Use tools for numerical calculations.
                    """)
                .user(question)
                .advisors(SessionAdvisors.session(conversationId))
                .tools(courseTools)
                .call()
                .content();
    }
}
