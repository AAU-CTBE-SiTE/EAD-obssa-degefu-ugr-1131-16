package com.ob22a.ai_service.repository;

import com.ob22a.ai_service.model.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
}
