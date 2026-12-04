package com.ob22a.ai_service.dto;

import jakarta.validation.constraints.NotBlank;

public record AskRequest(

        @NotBlank(message = "Question is required")
        String question
) {}
