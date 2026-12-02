package io.jayendra.platform.order.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import io.jayendra.platform.order.domain.OrderEntity;

public interface OrderEntityRepository extends JpaRepository<OrderEntity, UUID> {
}
