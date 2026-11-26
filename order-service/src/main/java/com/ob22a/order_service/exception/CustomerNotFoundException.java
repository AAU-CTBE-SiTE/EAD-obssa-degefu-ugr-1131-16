package com.ob22a.order_service.exception;

public class CustomerNotFoundException extends RuntimeException {

    public CustomerNotFoundException(Long customerId) {
        super("Customer with ID " + customerId + " does not exist");
    }
}
