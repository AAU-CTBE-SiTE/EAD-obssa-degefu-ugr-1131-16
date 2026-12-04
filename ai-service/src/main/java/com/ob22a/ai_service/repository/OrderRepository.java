package com.ob22a.ai_service.repository;

import com.ob22a.ai_service.model.CustomerOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {

    long countByCustomerId(Long customerId);

    List<CustomerOrder> findByCustomerId(Long customerId);

    @Query("""
            select o from CustomerOrder o
            join o.items i
            join i.product p
            where lower(p.name) like lower(concat('%', :productName, '%'))
            """)
    List<CustomerOrder> findOrdersContainingProduct(@Param("productName") String productName);

    @Query("""
            select coalesce(sum(i.quantity), 0) from OrderItem i
            join i.product p
            where lower(p.name) like lower(concat('%', :productName, '%'))
            """)
    long sumQuantityForProduct(@Param("productName") String productName);

    @Query("""
            select o.customerId, count(o)
            from CustomerOrder o
            group by o.customerId
            order by count(o) desc
            """)
    List<Object[]> countOrdersGroupedByCustomer();
}
