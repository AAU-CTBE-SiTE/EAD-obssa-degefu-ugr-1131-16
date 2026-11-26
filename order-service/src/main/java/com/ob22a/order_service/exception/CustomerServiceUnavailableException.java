package com.ob22a.order_service.exception;

public class CustomerServiceUnavailableException extends RuntimeException {

    public CustomerServiceUnavailableException() {
        super("Customer Service is currently unavailable");
    }

    public CustomerServiceUnavailableException(String message) {
        super(message);
    }
}
