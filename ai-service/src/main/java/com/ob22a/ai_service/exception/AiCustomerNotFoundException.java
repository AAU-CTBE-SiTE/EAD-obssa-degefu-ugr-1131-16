package com.ob22a.ai_service.exception;

public class AiCustomerNotFoundException extends RuntimeException {

    public AiCustomerNotFoundException(Long customerId) {
        super("Customer not found in AI dataset with id: " + customerId);
    }
}
