package io.jayendra.platform.inventory.repository;

import io.jayendra.platform.inventory.domain.InventoryReservation;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InventoryReservationRepository extends JpaRepository<InventoryReservation, UUID> {
    Optional<InventoryReservation> findByOrderId(UUID orderId);

    @Modifying
    @Query(value = """
        INSERT INTO inventory_reservations (id, order_id, product_id, quantity, status, created_at)
        VALUES (:id, :orderId, :productId, :quantity, :status, CURRENT_TIMESTAMP)
        ON CONFLICT (order_id) DO NOTHING
        """, nativeQuery = true)
    int insertIfAbsent(@Param("id") UUID id, @Param("orderId") UUID orderId,
                       @Param("productId") UUID productId, @Param("quantity") int quantity,
                       @Param("status") String status);
}
