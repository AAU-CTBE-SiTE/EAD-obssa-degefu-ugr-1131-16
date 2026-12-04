package com.ob22a.bank.web.dto;

import java.time.Instant;

public record TransferResponse(
        String id,
        String fromAccountId,
        String toAccountId,
        String amount,
        String currency,
        String status,
        Instant createdAt
) {}
