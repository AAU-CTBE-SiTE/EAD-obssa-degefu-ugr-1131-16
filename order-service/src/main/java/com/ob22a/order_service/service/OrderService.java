package com.ob22a.order_service.service;

import com.ob22a.order_service.client.CustomerClient;
import com.ob22a.order_service.dto.*;
import com.ob22a.order_service.exception.OrderNotFoundException;
import com.ob22a.order_service.model.Order;
import com.ob22a.order_service.model.OrderItem;
import com.ob22a.order_service.model.OrderStatus;
import com.ob22a.order_service.repository.OrderRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final CustomerClient customerClient;

    public OrderService(
            OrderRepository orderRepository,
            CustomerClient customerClient) {

        this.orderRepository = orderRepository;
        this.customerClient = customerClient;
    }

    public OrderResponse createOrder(CreateOrderRequest request) {

        // Verify customer exists and is active
        CustomerResponse customer =
                customerClient.getCustomerById(request.customerId());

        if (!customer.active()) {
            throw new IllegalArgumentException(
                    "Cannot create order for an inactive customer"
            );
        }

        // Convert request items to embedded order items
        List<OrderItem> items = request.items()
                .stream()
                .map(item -> new OrderItem(
                        item.productId(),
                        item.productName(),
                        item.quantity(),
                        item.unitPrice()
                ))
                .toList();

        // Calculate order total
        double totalAmount = items.stream()
                .mapToDouble(item -> item.getQuantity() * item.getUnitPrice())
                .sum();

        // Create order
        Order order = new Order();

        order.setCustomerId(request.customerId());
        order.setItems(items);
        order.setTotalAmount(totalAmount);
        order.setStatus(OrderStatus.PENDING);
        order.setOrderDate(LocalDateTime.now());
        order.setShippingAddress(request.shippingAddress());

        Order savedOrder = orderRepository.save(order);

        return toResponse(savedOrder);
    }

    public OrderResponse getOrderById(String orderId) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));

        return toResponse(order);
    }

    public List<OrderResponse> getAllOrders() {

        return orderRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public CustomerOrdersResponse getOrdersByCustomer(Long customerId) {

        // Retrieve customer from Customer Service
        CustomerResponse customer =
                customerClient.getCustomerById(customerId);

        // Retrieve orders from MongoDB
        List<OrderResponse> orders = orderRepository
                .findByCustomerId(customerId)
                .stream()
                .map(this::toResponse)
                .toList();

        return new CustomerOrdersResponse(
                customer,
                orders,
                orders.size()
        );
    }

    public void deleteOrder(String orderId) {

        if (!orderRepository.existsById(orderId)) {
            throw new OrderNotFoundException(orderId);
        }

        orderRepository.deleteById(orderId);
    }

    private OrderResponse toResponse(Order order) {

        return new OrderResponse(
                order.getId(),
                order.getCustomerId(),
                order.getItems(),
                order.getTotalAmount(),
                order.getStatus(),
                order.getOrderDate(),
                order.getShippingAddress()
        );
    }
}