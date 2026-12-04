package com.ob22a.ai_service.exception;

public class AiProductNotFoundException extends RuntimeException {

    public AiProductNotFoundException(String productName) {
        super("Product not found in AI dataset: " + productName);
    }
}
