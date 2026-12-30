package com.thorben.janssen.spring.ai.tools.order;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @Query("SELECT o FROM Order o LEFT JOIN FETCH o.orderPositions WHERE o.id = :orderId AND o.customerId = :customerId")
    Order findOrderWithItems(Long orderId, Long customerId);

    @Query("SELECT o FROM Order o LEFT JOIN FETCH o.orderPositions WHERE o.customerId = :customerId")
    List<Order> findByCustomerId(Long customerId);

    Optional<Order> findByIdAndCustomerId(Long id, Long customerId);
}
