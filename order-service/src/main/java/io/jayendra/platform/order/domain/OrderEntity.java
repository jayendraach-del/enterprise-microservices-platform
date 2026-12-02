package io.jayendra.platform.order.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "orders", indexes = @Index(name = "idx_order_customer", columnList = "customerId"))
public class OrderEntity {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(nullable=false) private UUID customerId;
    @Column(nullable=false) private UUID productId;
    @Column(nullable=false) private int quantity;
    @Column(nullable=false, length=24) private String status = "CREATED";
    @Column(nullable=false) private Instant createdAt = Instant.now();
    protected OrderEntity() {}
    public OrderEntity(UUID customerId, UUID productId, int quantity) {
        this.customerId=customerId; this.productId=productId; this.quantity=quantity;
    }
    public UUID getId(){return id;} public UUID getCustomerId(){return customerId;}
    public UUID getProductId(){return productId;} public int getQuantity(){return quantity;}
    public String getStatus(){return status;} public Instant getCreatedAt(){return createdAt;}
}
