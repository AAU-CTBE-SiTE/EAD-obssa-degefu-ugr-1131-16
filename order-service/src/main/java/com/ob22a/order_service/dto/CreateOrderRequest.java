package com.ob22a.order_service.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

public record CreateOrderRequest(

        @NotNull(message = "Customer ID is required")
        @Positive(message = "Customer ID must be positive")
        Long customerId,

        @NotEmpty(message = "Order must contain at least one item")
        List<@Valid OrderItemRequest> items,

        @NotBlank(message = "Shipping address is required")
        String shippingAddress

) {

    public record OrderItemRequest(

            @NotBlank(message = "Product ID is required")
            String productId,

            @NotBlank(message = "Product name is required")
            String productName,

            @Positive(message = "Quantity must be greater than zero")
            int quantity,

            @Positive(message = "Unit price must be greater than zero")
            double unitPrice

    ) {}
}
