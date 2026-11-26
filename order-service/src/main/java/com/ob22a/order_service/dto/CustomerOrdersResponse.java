package com.ob22a.order_service.dto;

import java.util.List;

public record CustomerOrdersResponse(

        CustomerResponse customer,

        List<OrderResponse> orders,

        int totalOrders

) {}
