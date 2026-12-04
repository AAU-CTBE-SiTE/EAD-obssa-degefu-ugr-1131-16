package com.ob22a.bank.web.dto;

import java.time.Instant;

public record TransactionResponse(
        String id,
        String accountId,
        String amount,
        Instant bookedAt,
        String transferId,
        String description
) {}
