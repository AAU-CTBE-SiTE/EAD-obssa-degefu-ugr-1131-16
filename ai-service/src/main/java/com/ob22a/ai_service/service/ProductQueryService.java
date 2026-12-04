package com.ob22a.ai_service.service;

import com.ob22a.ai_service.exception.AiProductNotFoundException;
import com.ob22a.ai_service.model.Product;
import com.ob22a.ai_service.repository.ProductRepository;
import org.springframework.stereotype.Service;

@Service
public class ProductQueryService {

    private final ProductRepository productRepository;

    public ProductQueryService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public Product requireProductByName(String productName) {
        return productRepository.findFirstByNameContainingIgnoreCase(productName)
                .orElseThrow(() -> new AiProductNotFoundException(productName));
    }
}
