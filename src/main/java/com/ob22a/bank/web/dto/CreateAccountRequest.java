package com.ob22a.bank.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CreateAccountRequest(

        @NotBlank
        @Pattern(regexp = "\\d+(\\.\\d{1,2})?", message = "openingBalance must be a decimal string")
        String openingBalance,

        @NotBlank
        @Pattern(regexp = "[A-Z]{3}", message = "currency must be a 3-letter code")
        String currency
) {}
