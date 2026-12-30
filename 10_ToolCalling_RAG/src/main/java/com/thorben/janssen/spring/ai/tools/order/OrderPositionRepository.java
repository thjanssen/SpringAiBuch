package com.thorben.janssen.spring.ai.tools.order;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OrderPositionRepository extends JpaRepository<OrderPosition,Long> {

    Optional<OrderPosition> findByIdAndOrderCustomerId(Long id, Long customerId);
}
