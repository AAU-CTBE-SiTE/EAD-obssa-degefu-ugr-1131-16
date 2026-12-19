package com.ob22a.actuators_spring_boot_admin.service;

import com.ob22a.actuators_spring_boot_admin.models.Orders;
import com.ob22a.actuators_spring_boot_admin.repository.OrderRepo;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class OrderService {
    private final OrderRepo orderRepo;
    public OrderService(OrderRepo orderRepo) {
        this.orderRepo = orderRepo;
    }
    public List<Orders> getAllOrders() {
        return orderRepo.findAll();
    }
    public List<Orders> getOrdersByCustomerId(String customerId) {
        return orderRepo.findByCustomerId(customerId);
    }
    public Orders saveOrder(Orders orders) {
        return orderRepo.save(orders);
    }
    public void deleteOrder(String id) {
        orderRepo.deleteById(id);
    }
    public Optional<Orders> getOrderById(String id) {
        return orderRepo.findById(id);
    }
}

