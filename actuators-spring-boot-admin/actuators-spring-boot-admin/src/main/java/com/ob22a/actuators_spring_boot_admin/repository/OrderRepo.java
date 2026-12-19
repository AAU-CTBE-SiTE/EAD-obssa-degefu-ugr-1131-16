package com.ob22a.actuators_spring_boot_admin.repository;

import com.ob22a.actuators_spring_boot_admin.models.Orders;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface OrderRepo extends MongoRepository<Orders, String> {
    List<Orders> findByCustomerId(String customerId);
}
