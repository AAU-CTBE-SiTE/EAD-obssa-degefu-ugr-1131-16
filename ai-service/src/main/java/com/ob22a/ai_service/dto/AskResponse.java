package com.ob22a.ai_service.dto;

import java.util.Map;

public record AskResponse(
        String question,
        String answer,
        String intent,
        Map<String, Object> data
) {}
