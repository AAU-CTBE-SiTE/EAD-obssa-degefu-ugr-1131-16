package com.ob22a.bank.web.dto;

import jakarta.validation.constraints.Pattern;

public record PatchAccountRequest(

        @Pattern(regexp = "\\d+(\\.\\d{1,2})?", message = "balance must be a decimal string when provided")
        String balance
) {}
