package com.ob22a.ai_service.service;

import com.ob22a.ai_service.dto.QuestionIntent;

public record InterpretedQuestion(
        QuestionIntent intent,
        Long customerId,
        String productName
) {}
