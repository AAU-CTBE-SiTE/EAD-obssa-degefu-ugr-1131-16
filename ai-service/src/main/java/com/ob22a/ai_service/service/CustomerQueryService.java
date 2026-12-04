package com.ob22a.ai_service.service;

import com.ob22a.ai_service.exception.AiCustomerNotFoundException;
import com.ob22a.ai_service.model.Customer;
import com.ob22a.ai_service.repository.CustomerRepository;
import org.springframework.stereotype.Service;

@Service
public class CustomerQueryService {

    private final CustomerRepository customerRepository;

    public CustomerQueryService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    public Customer requireCustomer(Long customerId) {
        return customerRepository.findById(customerId)
                .orElseThrow(() -> new AiCustomerNotFoundException(customerId));
    }
}
