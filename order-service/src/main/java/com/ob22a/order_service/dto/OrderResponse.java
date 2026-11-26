package com.ob22a.order_service.dto;

import com.ob22a.order_service.model.OrderItem;
import com.ob22a.order_service.model.OrderStatus;

import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(
        String id,
        Long customerId,
        List<OrderItem> items,
        double totalAmount,
        OrderStatus status,
        LocalDateTime orderDate,
        String shippingAddress
) {}
