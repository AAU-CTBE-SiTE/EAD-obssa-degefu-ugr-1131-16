package com.ob22a.ai_service.service;

import com.ob22a.ai_service.model.Customer;
import com.ob22a.ai_service.model.CustomerOrder;
import com.ob22a.ai_service.model.OrderItem;
import com.ob22a.ai_service.repository.OrderRepository;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class OrderQueryService {

    private final OrderRepository orderRepository;
    private final CustomerQueryService customerQueryService;
    private final ProductQueryService productQueryService;

    public OrderQueryService(
            OrderRepository orderRepository,
            CustomerQueryService customerQueryService,
            ProductQueryService productQueryService) {
        this.orderRepository = orderRepository;
        this.customerQueryService = customerQueryService;
        this.productQueryService = productQueryService;
    }

    public Map<String, Object> orderCountByCustomer(Long customerId) {
        Customer customer = customerQueryService.requireCustomer(customerId);
        long count = orderRepository.countByCustomerId(customerId);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("customerId", customer.getId());
        data.put("customerName", customer.getFirstName() + " " + customer.getLastName());
        data.put("orderCount", count);
        return data;
    }

    public Map<String, Object> productsByCustomer(Long customerId) {
        Customer customer = customerQueryService.requireCustomer(customerId);
        List<CustomerOrder> orders = orderRepository.findByCustomerId(customerId);

        List<Map<String, Object>> purchases = new ArrayList<>();
        for (CustomerOrder order : orders) {
            for (OrderItem item : order.getItems()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("orderId", order.getId());
                row.put("productName", item.getProduct().getName());
                row.put("quantity", item.getQuantity());
                purchases.add(row);
            }
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("customerId", customer.getId());
        data.put("customerName", customer.getFirstName() + " " + customer.getLastName());
        data.put("purchases", purchases);
        return data;
    }

    public Map<String, Object> customersByProduct(String productName) {
        productQueryService.requireProductByName(productName);
        List<CustomerOrder> orders = orderRepository.findOrdersContainingProduct(productName);

        Set<Long> customerIds = new LinkedHashSet<>();
        for (CustomerOrder order : orders) {
            customerIds.add(order.getCustomerId());
        }

        List<Map<String, Object>> customers = new ArrayList<>();
        for (Long customerId : customerIds) {
            Customer customer = customerQueryService.requireCustomer(customerId);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("customerId", customer.getId());
            row.put("customerName", customer.getFirstName() + " " + customer.getLastName());
            customers.add(row);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("productName", productName);
        data.put("customers", customers);
        return data;
    }

    public Map<String, Object> quantityByProduct(String productName) {
        productQueryService.requireProductByName(productName);
        long totalUnits = orderRepository.sumQuantityForProduct(productName);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("productName", productName);
        data.put("totalUnitsOrdered", totalUnits);
        return data;
    }

    public Map<String, Object> topCustomerByOrders() {
        List<Object[]> rows = orderRepository.countOrdersGroupedByCustomer();
        if (rows.isEmpty()) {
            return Map.of("message", "No orders exist in the AI dataset");
        }

        Object[] top = rows.getFirst();
        Long customerId = ((Number) top[0]).longValue();
        long orderCount = ((Number) top[1]).longValue();
        Customer customer = customerQueryService.requireCustomer(customerId);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("customerId", customerId);
        data.put("customerName", customer.getFirstName() + " " + customer.getLastName());
        data.put("orderCount", orderCount);
        return data;
    }

    public Map<String, Object> whoOrderedWhat() {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (CustomerOrder order : orderRepository.findAll()) {
            Customer customer = customerQueryService.requireCustomer(order.getCustomerId());
            for (OrderItem item : order.getItems()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("customerId", customer.getId());
                row.put("customerName", customer.getFirstName() + " " + customer.getLastName());
                row.put("productName", item.getProduct().getName());
                row.put("quantity", item.getQuantity());
                row.put("orderId", order.getId());
                rows.add(row);
            }
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("orders", rows);
        return data;
    }
}
