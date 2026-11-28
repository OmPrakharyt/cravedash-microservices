package com.cravedash.delivery.repository;

import com.cravedash.delivery.model.DeliveryTimeSpan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DeliveryTimeSpanRepository extends JpaRepository<DeliveryTimeSpan, Long> {
    Optional<DeliveryTimeSpan> findByOrderId(Long orderId);
}
