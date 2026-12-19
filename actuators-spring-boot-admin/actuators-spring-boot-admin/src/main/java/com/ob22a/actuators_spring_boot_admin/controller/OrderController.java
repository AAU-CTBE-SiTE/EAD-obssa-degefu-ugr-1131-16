package com.ob22a.actuators_spring_boot_admin.controller;

import com.ob22a.actuators_spring_boot_admin.models.Orders;
import com.ob22a.actuators_spring_boot_admin.service.OrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orderService;
    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }
    @GetMapping("/allorders")
    public List<Orders> getAllOrders() {
        return orderService.getAllOrders();
    }
    @GetMapping("/customer/{customerId}")
    public List<Orders> getOrdersByCustomerId(@PathVariable String
                                                      customerId) {
        return orderService.getOrdersByCustomerId(customerId);
    }
    @PostMapping
    public Orders createOrder(@RequestBody Orders orders) {
        return orderService.saveOrder(orders);
    }
    @PutMapping("/{id}")
    public ResponseEntity<Orders> updateOrder(@PathVariable String id,
                                              @RequestBody Orders order) {
        order.setId(id);
        Orders updatedOrder = orderService.saveOrder(order);
        return ResponseEntity.ok(updatedOrder);
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteOrder(@PathVariable String id) {
        orderService.deleteOrder(id);
        return ResponseEntity.noContent().build();
    }
}
