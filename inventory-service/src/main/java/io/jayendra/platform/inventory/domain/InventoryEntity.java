package io.jayendra.platform.inventory.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "inventory", uniqueConstraints =
    @UniqueConstraint(name = "uk_inventory_product", columnNames = "product_id"))
public class InventoryEntity {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "product_id", nullable = false, updatable = false)
    private UUID productId;

    @PositiveOrZero @Column(nullable = false)
    private int availableQuantity;

    @PositiveOrZero @Column(nullable = false)
    private int reservedQuantity;

    @Version
    private long version;

    @UpdateTimestamp @Column(nullable = false)
    private Instant updatedAt;

    protected InventoryEntity() {}

    public InventoryEntity(UUID productId, int availableQuantity) {
        this.productId = productId;
        this.availableQuantity = availableQuantity;
        this.reservedQuantity = 0;
    }

    public void reserve(int quantity) {
        if (quantity <= 0 || quantity > availableQuantity) {
            throw new IllegalArgumentException("Invalid reservation quantity");
        }
        reservedQuantity = Math.addExact(reservedQuantity, quantity);
        availableQuantity -= quantity;
    }

    public UUID getId() { return id; }
    public UUID getProductId() { return productId; }
    public int getAvailableQuantity() { return availableQuantity; }
    public int getReservedQuantity() { return reservedQuantity; }
    public long getVersion() { return version; }
    public Instant getUpdatedAt() { return updatedAt; }
}
