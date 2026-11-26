package com.ob22a.order_service.exception;

public class OrderNotFoundException extends RuntimeException {

    public OrderNotFoundException(String orderId) {
        super("Order with ID " + orderId + " was not found");
    }
}
