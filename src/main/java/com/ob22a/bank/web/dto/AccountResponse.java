package com.ob22a.bank.web.dto;

public record AccountResponse(
        String id,
        String ownerId,
        String balance,
        String currency,
        long version
) {}
