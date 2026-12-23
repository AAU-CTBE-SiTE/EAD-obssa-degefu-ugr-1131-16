package com.ob22a.spring_ai.dto;

import java.util.List;

public record Quiz(
        String topic,
        List<Question> questions
) {
    public record Question(
            String question,
            List<String> options,
            String correctAnswer
    ) {}
}