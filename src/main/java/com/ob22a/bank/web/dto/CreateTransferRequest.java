package com.ob22a.bank.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CreateTransferRequest(

        @NotBlank
        String fromAccountId,

        @NotBlank
        String toAccountId,

        @NotBlank
        @Pattern(regexp = "\\d+(\\.\\d{1,2})?", message = "amount must be a decimal string")
        String amount,

        @NotBlank
        @Pattern(regexp = "[A-Z]{3}")
        String currency
) {}
