package com.ob22a.customer_service.dto;

import java.time.LocalDateTime;

public record CustomerResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        String phone,
        boolean active,
        LocalDateTime createdAt
) {}