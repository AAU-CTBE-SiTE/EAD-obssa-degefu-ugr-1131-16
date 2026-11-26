package com.ob22a.order_service.exception;

public class CustomerServiceErrorException extends RuntimeException {

    public CustomerServiceErrorException(String message) {
        super(message);
    }
}