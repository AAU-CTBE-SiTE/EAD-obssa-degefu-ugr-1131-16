package com.ob22a.bank.web.dto;

import java.util.List;

public record AccountPageResponse(
        List<AccountResponse> items,
        String nextCursor,
        int limit
) {}
