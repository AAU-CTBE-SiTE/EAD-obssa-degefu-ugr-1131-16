package com.ob22a.order_service.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;

@Document(collection = "orders")
@Getter
@Setter
@NoArgsConstructor
public class Order {

    @Id
    private String id;

    private Long customerId;

    private List<OrderItem> items;

    private double totalAmount;

    private OrderStatus status;

    private LocalDateTime orderDate;

    private String shippingAddress;
}
